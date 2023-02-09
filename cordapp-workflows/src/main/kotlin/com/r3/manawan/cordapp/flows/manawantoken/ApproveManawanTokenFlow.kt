package com.r3.manawan.cordapp.flows.manawantoken

import co.paralleluniverse.fibers.Suspendable
import com.r3.corda.lib.accounts.contracts.states.AccountInfo
import com.r3.corda.lib.ci.workflows.SyncKeyMappingFlow
import com.r3.corda.lib.ci.workflows.SyncKeyMappingFlowHandler
import com.r3.manawan.cordapp.contracts.ManawanTokenContract
import com.r3.manawan.cordapp.flows.BaseInitiator
import com.r3.manawan.cordapp.flows.FlowResult
import com.r3.manawan.cordapp.flows.StatusCode
import com.r3.manawan.cordapp.flows.localDate
import com.r3.manawan.cordapp.flows.payment.IssueSchedulePayments
import com.r3.manawan.cordapp.services.manawantoken.ManawanTokenFinderService
import com.r3.manawan.cordapp.services.payment.PaymentFinderService
import com.r3.manawan.cordapp.states.ApprovalStatus
import com.r3.manawan.cordapp.states.ManawanToken
import com.r3.manawan.cordapp.states.PaymentData
import com.r3.manawan.cordapp.states.PaymentState
import com.r3.manawan.cordapp.states.PaymentStatus
import com.r3.manawan.cordapp.util.Parties
import java.util.UUID
import net.corda.core.contracts.StateAndRef
import net.corda.core.flows.FinalityFlow
import net.corda.core.flows.FlowLogic
import net.corda.core.flows.FlowSession
import net.corda.core.flows.InitiatedBy
import net.corda.core.flows.InitiatingFlow
import net.corda.core.flows.ReceiveFinalityFlow
import net.corda.core.flows.StartableByRPC
import net.corda.core.flows.StartableByService
import net.corda.core.transactions.TransactionBuilder

/*
 * Run by the Manawan Platform
 */
@InitiatingFlow
@StartableByRPC
@StartableByService
class ApproveManawanToken(
    val manawanTokenId: UUID,
    val approver: String,
    val status: ApprovalStatus
) : BaseInitiator<UUID>() {

    @Suspendable
    override fun call(): FlowResult<UUID> {
        val notary = serviceHub.networkMapCache.notaryIdentities[0]
        val finderService: ManawanTokenFinderService = serviceHub.cordaService(ManawanTokenFinderService::class.java)

        // Find the ManawanToken input state with the correct id
        lateinit var currentTokenState: StateAndRef<ManawanToken>
        try {
            currentTokenState = finderService.findStateAndRefById(manawanTokenId)
        } catch (e: Exception) {
            return FlowResult.Error(StatusCode.UNKNOWN_manawan_TOKEN, e, manawanTokenId.toString())
        }

        val (investorAccountInfo, _) = try {
            lookupAccountAndParty(Parties.INVESTOR, currentTokenState.state.data.investorName)
        } catch (e: Exception) {
            return FlowResult.Error(StatusCode.UNKNOWN_ACCOUNT, e, currentTokenState.state.data.investorName)
        }

        val (manawanAccountInfo, manawanParty) = try {
            lookupAccountAndParty(Parties.manawan, Parties.manawan.partyName)
        } catch (e: Exception) {
            e.printStackTrace()
            return FlowResult.Error(StatusCode.UNKNOWN_ACCOUNT, e, Parties.manawan.partyName)
        }

        val outputState = currentTokenState.state.data.copy(
            approvalStatus = ApprovalStatus.APPROVED,
            approvedBy = approver,
            approvedDate = serviceHub.localDate()
        )

        lateinit var builder: TransactionBuilder
        try {
            builder = TransactionBuilder(notary)
                .addCommand(
                    ManawanTokenContract.Commands.Approve(investorApproval = status),
                    listOf(ourIdentity.owningKey)
                )
                .addInputState(currentTokenState)
                .addOutputState(outputState)
            builder.verify(serviceHub)
        } catch (e: Exception) {
            return FlowResult.Error(StatusCode.CONTRACT_VERIFICATION_FAILURE, e, "ManawanTokenContract", "Approve")
        }

        val paymentFinderSerivce = serviceHub.cordaService(PaymentFinderService::class.java)
        val upfrontFees = paymentFinderSerivce.findPaymentByTokenIdAndStatus(
            tokenId = currentTokenState.state.data.id,
            status = PaymentStatus.PLATFORM_FEE_UPFRONT
        )
        if (upfrontFees.isEmpty())
            subFlow(
                IssueSchedulePayments(
                    buildPlatformUpfrontFeePayment(
                        currentTokenState.state.data,
                        investorAccountInfo,
                        manawanAccountInfo
                    )
                )
            )

        val ptx = serviceHub.signInitialTransaction(builder)
        val session: FlowSession = initiateFlow(investorAccountInfo.host)

        // Sync locally-created keys to other party
        subFlow(SyncKeyMappingFlow(session, listOf(manawanParty)))

        subFlow(FinalityFlow(ptx, listOf(session)))
        return FlowResult.Success(manawanTokenId)
    }

    private fun buildPlatformUpfrontFeePayment(
        token: ManawanToken,
        manawanAccount: AccountInfo,
        investorAccount: AccountInfo
    ): List<PaymentData> {

        val payments = mutableListOf<PaymentData>()
        payments.add(
            PaymentData(
                state = PaymentState.SCHEDULED,
                type = PaymentStatus.PLATFORM_FEE_UPFRONT,
                tokenId = token.id,
                fromAccount = investorAccount.identifier.id,
                toAccount = manawanAccount.identifier.id,
                scheduledDate = serviceHub.localDate(),
                scheduledAmount = (token.plannedNominal * token.upfrontFeePercent * 0.01)
            )
        )
        return payments
    }
}

/*
 * Run by the Investor
 */
@InitiatedBy(ApproveManawanToken::class)
class ManawanTokenApprovalResponder(val counterpartySession: FlowSession) : FlowLogic<Unit>() {
    @Suspendable
    override fun call(): Unit {
        logger.info("Running Flow: ManawanTokenApprovalResponder on " + ourIdentity)
        subFlow(SyncKeyMappingFlowHandler(counterpartySession))
        subFlow(ReceiveFinalityFlow(counterpartySession))
    }
}