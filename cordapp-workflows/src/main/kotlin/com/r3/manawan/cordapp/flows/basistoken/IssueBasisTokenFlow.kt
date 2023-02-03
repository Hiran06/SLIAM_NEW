package com.r3.manawan.cordapp.flows.basistoken

import co.paralleluniverse.fibers.Suspendable
import com.r3.corda.lib.accounts.contracts.states.AccountInfo
import com.r3.corda.lib.accounts.workflows.flows.ShareStateAndSyncAccounts
import com.r3.corda.lib.ci.workflows.SyncKeyMappingFlow
import com.r3.corda.lib.ci.workflows.SyncKeyMappingFlowHandler
import com.r3.manawan.cordapp.contracts.BasisTokenContract
import com.r3.manawan.cordapp.flows.BaseInitiator
import com.r3.manawan.cordapp.flows.FlowResult
import com.r3.manawan.cordapp.flows.StatusCode
import com.r3.manawan.cordapp.flows.localDate
import com.r3.manawan.cordapp.flows.payment.IssueSchedulePayments
import com.r3.manawan.cordapp.services.manawantoken.ManawanTokenFinderService
import com.r3.manawan.cordapp.states.BasisToken
import com.r3.manawan.cordapp.states.BasisTokenData
import com.r3.manawan.cordapp.states.BasisTokenIdentifier
import com.r3.manawan.cordapp.states.BasisTokenStatus
import com.r3.manawan.cordapp.states.PaymentData
import com.r3.manawan.cordapp.states.PaymentState
import com.r3.manawan.cordapp.states.PaymentStatus
import com.r3.manawan.cordapp.util.Parties
import java.math.RoundingMode
import java.util.Arrays
import java.util.Currency
import java.util.UUID
import net.corda.core.contracts.Amount
import net.corda.core.contracts.requireThat
import net.corda.core.flows.CollectSignaturesFlow
import net.corda.core.flows.FinalityFlow
import net.corda.core.flows.FlowException
import net.corda.core.flows.FlowLogic
import net.corda.core.flows.FlowSession
import net.corda.core.flows.InitiatedBy
import net.corda.core.flows.InitiatingFlow
import net.corda.core.flows.ReceiveFinalityFlow
import net.corda.core.flows.SignTransactionFlow
import net.corda.core.flows.StartableByRPC
import net.corda.core.transactions.SignedTransaction
import net.corda.core.transactions.TransactionBuilder
import net.corda.core.utilities.unwrap

@InitiatingFlow
@StartableByRPC
class BasisTokenIssueInitiator(
    val originatorAccountId: UUID,
    val basisTokenData: BasisTokenData
) : BaseInitiator<BasisTokenIdentifier>() {

    private val EUR: Currency = Currency.getInstance("EUR")

    @Suspendable
    override fun call(): FlowResult<BasisTokenIdentifier> {
        logger.info("Running flow BasisTokenIssueInitiator")
        val notary = serviceHub.networkMapCache.notaryIdentities[0]

        logger.info("Looking for manawan account")
        val (manawanAccountInfo, manawanParty) = try {
            lookupAccountAndParty(Parties.manawan, Parties.manawan.partyName)
        } catch (e: Exception) {
            return FlowResult.Error(StatusCode.UNKNOWN_ACCOUNT, e, Parties.manawan.partyName)
        }

        // Initiate flow
        val session: FlowSession = initiateFlow(manawanParty)

        logger.info("Looking for originator account $originatorAccountId")
        val (originatorAccountInfo, originatorParty) = try {
            lookupAccountAndParty(originatorAccountId)
        } catch (e: Exception) {
            logger.info("Unable to find Originator", e)
            return FlowResult.Error(StatusCode.UNKNOWN_ACCOUNT, e, originatorAccountId.toString())
        }

        subFlow(SyncKeyMappingFlow(session, listOf(originatorParty)))

        // Make sure there is a ManawanToken that can receive this BasisToken
        logger.info("Looking for eligible ManawanToken...")
        val manawanTokenId: UUID = try {
            session.sendAndReceive(UUID::class.java, basisTokenData).unwrap { it -> it }
        } catch (e: Exception) {
            logger.info("Unable to find manawan token", e)
            return FlowResult.Error(StatusCode.NO_ELIGIBLE_manawan_TOKEN, e,
                "Unable to find manawan token for basis token: $basisTokenData"
            )
        }
        logger.info("Found ManawanToken $manawanTokenId")

        val token = BasisToken(
            originator = originatorParty,
            manawan = manawanParty,
            id = UUID.randomUUID(),
            originatorId = basisTokenData.originatorId,
            originatorName = originatorAccountInfo.name,
            status = BasisTokenStatus.FILLED_INTO_manawan_TOKEN,
            manawanTokenId = manawanTokenId,
            businessType = basisTokenData.businessType,
            companyName = basisTokenData.companyName,
            customerId = basisTokenData.customerId,
            customerIndustryCode = basisTokenData.customerIndustryCode,
            customerCrefoScore = basisTokenData.customerCrefoScore,
            assetId = basisTokenData.assetId,
            assetPurchasePrice = Amount.fromDecimal(basisTokenData.assetPurchasePrice, EUR, RoundingMode.HALF_UP),
            contractStartDate = basisTokenData.contractStartDate,
            contractTermMonths = basisTokenData.termMonths,
            contractType = basisTokenData.contractType,
            residualValue = Amount.fromDecimal(basisTokenData.residualValue, EUR, RoundingMode.HALF_UP),
            monthlyRate = Amount.fromDecimal(basisTokenData.monthlyRate, EUR, RoundingMode.HALF_UP),
            monthlyInsuranceRate = Amount.fromDecimal(basisTokenData.monthlyInsuranceRate, EUR, RoundingMode.HALF_UP),
            leasingFactor = basisTokenData.leasingFactor,
            createdDate = serviceHub.localDate(),
            updatedDate = serviceHub.localDate()
        )

        logger.info("Scheduling leasing payments...")
        subFlow(
            IssueSchedulePayments(
                buildLeasingPaymentSchedule(token, originatorAccountInfo, manawanAccountInfo)
            )
        )

        lateinit var builder: TransactionBuilder
        try {
            builder = TransactionBuilder(notary)
                .addCommand(
                    BasisTokenContract.Commands.Issue(),
                    listOf(originatorParty.owningKey, manawanParty.owningKey)
                ).addOutputState(token)
            builder.verify(serviceHub)
        } catch (e: Exception) {
            return FlowResult.Error(StatusCode.CONTRACT_VERIFICATION_FAILURE, e, "BasisTokenContract", "Issue")
        }

        val partiallySignedTx =
            serviceHub.signInitialTransaction(builder, listOf(originatorParty.owningKey, ourIdentity.owningKey))

        logger.info("Collecting BasisToken sigs...")
        val fullySignedTx = subFlow(CollectSignaturesFlow(partiallySignedTx, Arrays.asList(session)))

        logger.info("Finalising BasisToken...")
        subFlow(FinalityFlow(fullySignedTx, Arrays.asList(session)))

        // Share with Manawan node
        logger.info("Syncing BasisToken with Manawan node...")
        subFlow(
            ShareStateAndSyncAccounts(
                fullySignedTx.toLedgerTransaction(serviceHub).outRef(0),
                manawanAccountInfo.host
            )
        )

        logger.info("BasisToken issuance complete.")
        return FlowResult.Success(BasisTokenIdentifier(token.id, manawanTokenId))
    }

    private fun buildLeasingPaymentSchedule(
        token: BasisToken,
        originatorAccount: AccountInfo,
        manawanAccount: AccountInfo
    ): List<PaymentData> =
        (0 until token.contractTermMonths).map {
            PaymentData(
                state = PaymentState.SCHEDULED,
                type = PaymentStatus.LEASING_PAYMENT,
                tokenId = token.id,
                fromAccount = originatorAccount.identifier.id,
                toAccount = manawanAccount.identifier.id,
                scheduledDate = token.contractStartDate.plusMonths(it.toLong()),
                scheduledAmount = (token.monthlyRate + token.monthlyInsuranceRate).toDecimal().toDouble()
            )
        }
}

@InitiatedBy(BasisTokenIssueInitiator::class)
class BasisTokenSigner(val counterpartySession: FlowSession) : FlowLogic<SignedTransaction>() {
    @Suspendable
    override fun call(): SignedTransaction {
        logger.info("Running flow BasisTokenSigner")

        subFlow(SyncKeyMappingFlowHandler(counterpartySession))

        val finderService: ManawanTokenFinderService = serviceHub.cordaService(ManawanTokenFinderService::class.java)

        val counterpartyData = counterpartySession.receive<BasisTokenData>()

        val crefoScore = counterpartyData.unwrap { data ->
            requireNotNull(data.customerCrefoScore) {"customerCrefoScore cannot be null"}
        }
        val totalClaim = counterpartyData.unwrap { data ->
            requireNotNull(data.monthlyRate)
            requireNotNull(data.monthlyInsuranceRate)
            requireNotNull(data.termMonths)
            requireNotNull(data.residualValue)
            (data.monthlyRate + data.monthlyInsuranceRate).toDouble() * data.termMonths + data.residualValue.toDouble()
        }
        finderService.findEligibleManawanToken(crefoScore, totalClaim)?.let { counterpartySession.send(it.state.data.id) }
            ?: throw FlowException("No eligible ManawanToken found")

        val signTransactionFlow = object : SignTransactionFlow(counterpartySession) {
            override fun checkTransaction(stx: SignedTransaction) = requireThat {
                //Addition checks
            }
        }
        subFlow(signTransactionFlow)
        return subFlow(ReceiveFinalityFlow(counterpartySession))
    }
}