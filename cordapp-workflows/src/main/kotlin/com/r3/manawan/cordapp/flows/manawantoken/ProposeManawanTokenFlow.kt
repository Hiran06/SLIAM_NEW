package com.r3.manawan.cordapp.flows.manawantoken

import co.paralleluniverse.fibers.Suspendable
import com.r3.corda.lib.ci.workflows.SyncKeyMappingFlow
import com.r3.corda.lib.ci.workflows.SyncKeyMappingFlowHandler
import com.r3.manawan.cordapp.contracts.ManawanTokenContract
import com.r3.manawan.cordapp.flows.BaseInitiator
import com.r3.manawan.cordapp.flows.FlowResult
import com.r3.manawan.cordapp.flows.StatusCode
import com.r3.manawan.cordapp.flows.localDate
import com.r3.manawan.cordapp.states.ApprovalStatus
import com.r3.manawan.cordapp.states.ManawanToken
import com.r3.manawan.cordapp.states.ManawanTokenData
import com.r3.manawan.cordapp.util.Parties
import java.util.UUID
import net.corda.core.contracts.requireThat
import net.corda.core.flows.CollectSignaturesFlow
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

//
// Runs on the Manawan node
//
@InitiatingFlow
@StartableByRPC
class ProposeManawanToken (
    val manawanTokenData: ManawanTokenData
) : BaseInitiator<UUID>() {

    @Suspendable
    override fun call(): FlowResult<UUID> {
        val notary = serviceHub.networkMapCache.notaryIdentities[0]

        logger.info("Looking up investor account ${manawanTokenData.investorName}...")

        val (_, investorParty) = try {
            lookupAccountAndParty(Parties.INVESTOR, manawanTokenData.investorName)
        } catch (e: Exception) {
            e.printStackTrace()
            return FlowResult.Error(StatusCode.UNKNOWN_ACCOUNT, e, manawanTokenData.investorName)
        }

        logger.info("Looking up Manawan account...")

        val (_, manawanParty) = try {
            lookupAccountAndParty(Parties.manawan, Parties.manawan.partyName)
        } catch (e: Exception) {
            e.printStackTrace()
            return FlowResult.Error(StatusCode.UNKNOWN_ACCOUNT, e, Parties.manawan.partyName)
        }

        val session: FlowSession = initiateFlow(investorParty)

        // Sync locally-created keys to other party
        subFlow(SyncKeyMappingFlow(session, listOf(manawanParty)))

        // Create the output state
        val token = ManawanToken(
            investor = investorParty,
            manawan = manawanParty,
            id = UUID.randomUUID(),
            investorName = manawanTokenData.investorName,
            startDate = manawanTokenData.startDate,
            crefoLowerBound = manawanTokenData.crefoLowerBound,
            crefoUpperBound = manawanTokenData.crefoUpperBound,
            companyMaxConcentrationPercent = manawanTokenData.companyMaxConcentrationPercent,
            industryMaxConcentrationPercent = manawanTokenData.industryMaxConcentrationPercent,
            plannedNominal = manawanTokenData.plannedNominal,
            rampUpPeriod = manawanTokenData.rampUpPeriod,
            nominalCouponPercent = manawanTokenData.nominalCouponPercent,
            couponPaymentFrequencyMonths = manawanTokenData.couponPaymentFrequencyMonths,
            approvalStatus = ApprovalStatus.UNAPPROVED,
            creditRating = manawanTokenData.creditRating,
            esgRating = manawanTokenData.esgRating,
            createdBy = manawanTokenData.createdBy,
            createdDate = serviceHub.localDate(),
            assetType = manawanTokenData.assetType,
            tokenName = manawanTokenData.tokenName,
            assetResidualValuePercent = manawanTokenData.assetResidualValuePercent,
            originatorNames = manawanTokenData.originatorNames,
            discountPercent = manawanTokenData.discountPercent,
            maxLeasingPeriod = manawanTokenData.maxLeasingPeriod,
            couponPaymentOffset = manawanTokenData.couponPaymentOffset,
            upfrontFeePercent = manawanTokenData.upfrontFeePercent,
            runningFeePercent = manawanTokenData.runningFeePercent,
            cashPayoutPercent = manawanTokenData.cashPayoutPercent,
            maxAverageCrefoScore = manawanTokenData.maxAverageCrefoScore,
            notionalValue = manawanTokenData.notionalValue
        )

        logger.info("Building transaction...")

        // Build the transaction
        lateinit var builder: TransactionBuilder
        try {
            builder = TransactionBuilder(notary)
                .addCommand(ManawanTokenContract.Commands.Propose(), listOf(manawanParty.owningKey, investorParty.owningKey))
                .addOutputState(token)
            builder.verify(serviceHub)
        } catch (e: Exception) {
            e.printStackTrace()
            return FlowResult.Error(
                StatusCode.CONTRACT_VERIFICATION_FAILURE,
                e,
                "ManawanTokenContract", "Propose")
        }

        logger.info("Signing transaction...")

        val partiallySignedTx = serviceHub.signInitialTransaction(builder, listOf(manawanParty.owningKey, ourIdentity.owningKey))

        logger.info("Requesting sigs...")
        val fullySignedTx = subFlow(CollectSignaturesFlow(partiallySignedTx, listOf(session)))

        logger.info("Finalising...")
        subFlow(FinalityFlow(fullySignedTx, listOf(session)))

        logger.info("Done.")
        return FlowResult.Success(token.id)
    }
}

@InitiatedBy(ProposeManawanToken::class)
class ManawanTokenProposalResponder(val counterpartySession: FlowSession) : FlowLogic<SignedTransaction>() {

    @Suspendable
    override fun call(): SignedTransaction {
        logger.info("Running Flow: ManawanTokenProposalResponder on " + ourIdentity)

        subFlow(SyncKeyMappingFlowHandler(counterpartySession))

        val signTransactionFlow = object : SignTransactionFlow(counterpartySession) {
            override fun checkTransaction(stx: SignedTransaction) = requireThat {
                //Addition checks
            }
        }
        subFlow(signTransactionFlow)
        return subFlow(ReceiveFinalityFlow(counterpartySession))
    }
}