package com.r3.manawan.cordapp.flows.payment

import co.paralleluniverse.fibers.Suspendable
import com.r3.corda.lib.accounts.workflows.accountService
import com.r3.manawan.cordapp.contracts.PaymentContract
import com.r3.manawan.cordapp.flows.BaseInitiator
import com.r3.manawan.cordapp.flows.FlowResult
import com.r3.manawan.cordapp.flows.StatusCode
import com.r3.manawan.cordapp.flows.localDate
import com.r3.manawan.cordapp.services.manawantoken.ManawanTokenAnalyticsService
import com.r3.manawan.cordapp.states.ManawanToken
import com.r3.manawan.cordapp.states.Payment
import com.r3.manawan.cordapp.states.PaymentState
import com.r3.manawan.cordapp.states.PaymentStatus
import com.r3.manawan.cordapp.util.Parties
import java.util.UUID
import net.corda.core.contracts.StateAndRef
import net.corda.core.contracts.requireThat
import net.corda.core.flows.CollectSignatureFlow
import net.corda.core.flows.FinalityFlow
import net.corda.core.flows.FlowLogic
import net.corda.core.flows.FlowSession
import net.corda.core.flows.InitiatedBy
import net.corda.core.flows.InitiatingFlow
import net.corda.core.flows.ReceiveFinalityFlow
import net.corda.core.flows.SignTransactionFlow
import net.corda.core.flows.StartableByRPC
import net.corda.core.transactions.SignedTransaction
import net.corda.core.transactions.TransactionBuilder

/**
 * Flow class which creates PaymentState with status = [DIRECTLY_CONFIRMED] to record the running fee amount for a Manawan token on ledger
 */
@InitiatingFlow
@StartableByRPC
class CreateRunningFeePayments(private val tokenStateAndRef: StateAndRef<ManawanToken>) : BaseInitiator<UUID>() {

    @Suspendable
    override fun call(): FlowResult<UUID> {
        val notary = serviceHub.networkMapCache.notaryIdentities[0]

        val manawanToken = tokenStateAndRef.state.data
        logger.info("Looking up Manawan account ...")
        val (manawanAccount, manawanParty) = try {
            lookupManawanAccountAndParty()
        } catch (e: Exception) {
            e.printStackTrace()
            return FlowResult.Error(StatusCode.UNKNOWN_ACCOUNT, e, Parties.manawan.partyName)
        }

        val (_, investorParty) = try {
            lookupAccountAndParty(Parties.INVESTOR, manawanToken.investorName)
        } catch (e: Exception) {
            e.printStackTrace()
            return FlowResult.Error(StatusCode.UNKNOWN_ACCOUNT, e, manawanToken.investorName)
        }

        logger.info("Get investors account UUID")
        val investorUUID = accountService.accountIdForKey(manawanToken.investor.owningKey) ?: return FlowResult.Error(
            StatusCode.UNKNOWN_ACCOUNT,
            null,
            manawanToken.investorName
        )

        val manawanTokenAnalyticsService = serviceHub.cordaService(ManawanTokenAnalyticsService::class.java)
        val amount = manawanTokenAnalyticsService.calculateRunningFee(manawanToken)
        logger.info("Prepare a Payment output state from $investorUUID to ${manawanAccount.identifier.id}")
        val output = Payment(
            sender = investorParty,
            receiver = manawanParty,
            id = UUID.randomUUID(),
            state = PaymentState.DIRECTLY_CONFIRMED,
            type = PaymentStatus.PLATFORM_MONTHLY_RUNNING_FEE,
            tokenId = manawanToken.id,
            fromAccount = investorUUID,
            toAccount = manawanAccount.identifier.id,
            scheduledDate = serviceHub.localDate().plusMonths(1),
            paidDate = serviceHub.localDate().plusMonths(1),
            scheduledAmount = amount,
            createdDate = serviceHub.localDate(),
            updatedDate = serviceHub.localDate(),
            paidAmount = amount
        )

        logger.info("Building transaction...")
        lateinit var builder: TransactionBuilder
        try {
            builder = TransactionBuilder(notary)
                .addCommand(
                    PaymentContract.Commands.DirectConfirmPayment(),
                    listOf(investorParty.owningKey, manawanParty.owningKey)
                )
                .addOutputState(output)
                .addReferenceState(tokenStateAndRef.referenced())
            builder.verify(serviceHub)
        } catch (e: Exception) {
            e.printStackTrace()
            return FlowResult.Error(
                StatusCode.CONTRACT_VERIFICATION_FAILURE,
                e,
                "PaymentContract", "CreateRunningFeesPayment"
            )
        }

        logger.info("Signing transaction...")
        val partiallySignedTx =
            serviceHub.signInitialTransaction(builder, listOf(investorParty.owningKey, ourIdentity.owningKey))

        logger.info("Initiate a flow session with Manawan party")
        val session = initiateFlow(manawanAccount.host)

        logger.info("Requesting sigs...")
        val conterPartySig =
            subFlow(CollectSignatureFlow(partiallySignedTx, session, listOfNotNull(manawanParty.owningKey)))

        logger.info("Finalising...")
        val fullySignedTx = partiallySignedTx.withAdditionalSignatures(conterPartySig)
        subFlow(FinalityFlow(fullySignedTx, listOf(session)))

        return FlowResult.Success(output.id)
    }
}

@Suppress("UNUSED")
@InitiatedBy(CreateRunningFeePayments::class)
class CreateRunningFeePaymentsResponder(val counterpartySession: FlowSession) : FlowLogic<SignedTransaction>() {

    @Suspendable
    override fun call(): SignedTransaction {
        logger.info("Running Flow: CreateRunningFeePaymentsResponder on $ourIdentity")

        val signTransactionFlow = object : SignTransactionFlow(counterpartySession) {
            override fun checkTransaction(stx: SignedTransaction) = requireThat {
                //Addition checks
            }
        }
        subFlow(signTransactionFlow)
        return subFlow(ReceiveFinalityFlow(counterpartySession))
    }
}