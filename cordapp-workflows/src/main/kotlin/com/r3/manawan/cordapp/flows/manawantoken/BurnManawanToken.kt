package com.r3.manawan.cordapp.flows.manawantoken

import co.paralleluniverse.fibers.Suspendable
import com.r3.manawan.cordapp.contracts.ManawanTokenContract
import com.r3.manawan.cordapp.contracts.PaymentContract
import com.r3.manawan.cordapp.flows.BaseInitiator
import com.r3.manawan.cordapp.flows.FlowResult
import com.r3.manawan.cordapp.flows.StatusCode
import com.r3.manawan.cordapp.flows.localDate
import com.r3.manawan.cordapp.schema.ManawanSchemaV1
import com.r3.manawan.cordapp.services.manawantoken.ManawanTokenFinderService
import com.r3.manawan.cordapp.services.payment.PaymentFinderService
import com.r3.manawan.cordapp.states.BasisToken
import com.r3.manawan.cordapp.states.ManawanToken
import com.r3.manawan.cordapp.states.Payment
import com.r3.manawan.cordapp.states.PaymentState
import com.r3.manawan.cordapp.states.PaymentStatus
import com.r3.manawan.cordapp.util.Parties
import java.util.UUID
import net.corda.core.contracts.StateAndRef
import net.corda.core.contracts.TimeWindow
import net.corda.core.flows.FinalityFlow
import net.corda.core.flows.FlowLogic
import net.corda.core.flows.FlowSession
import net.corda.core.flows.InitiatedBy
import net.corda.core.flows.InitiatingFlow
import net.corda.core.flows.ReceiveFinalityFlow
import net.corda.core.flows.StartableByRPC
import net.corda.core.node.services.Vault
import net.corda.core.node.services.queryBy
import net.corda.core.node.services.vault.Builder.equal
import net.corda.core.node.services.vault.QueryCriteria.VaultCustomQueryCriteria
import net.corda.core.transactions.TransactionBuilder

@InitiatingFlow
@StartableByRPC
class BurnManawanToken(
    val manawanTokenId: UUID
) : BaseInitiator<UUID>() {

    @Suspendable
    override fun call(): FlowResult<UUID> {
        log("calling BurnManawanToken flow with manawanTokenId $manawanTokenId")

        val notary = serviceHub.networkMapCache.notaryIdentities[0]
        val finderService: ManawanTokenFinderService = serviceHub.cordaService(ManawanTokenFinderService::class.java)
        log("Looking up for Manawan account")
        val (manawanAccount, _) = try {
            lookupManawanAccountAndParty()
        } catch (e: Exception) {
            e.printStackTrace()
            return FlowResult.Error(StatusCode.UNKNOWN_ACCOUNT, e, Parties.manawan.partyName)
        }

        // Find the ManawanToken input state with the correct id
        lateinit var currentTokenState: StateAndRef<ManawanToken>
        try {
            currentTokenState = finderService.findStateAndRefById(manawanTokenId)
        } catch (e: Exception) {
            return FlowResult.Error(StatusCode.UNKNOWN_manawan_TOKEN, e, manawanTokenId.toString())
        }

        val (investorAccountInfo, investorParty) = try {
            lookupAccountAndParty(Parties.INVESTOR, currentTokenState.state.data.investorName)
        } catch (e: Exception) {
            return FlowResult.Error(StatusCode.UNKNOWN_ACCOUNT, e, currentTokenState.state.data.investorName)
        }

        // Check there are no unconsumed basis tokens
        val unconsumedCriteria = VaultCustomQueryCriteria(
            ManawanSchemaV1.PersistentBasisToken::manawanToken.equal(manawanTokenId)
        )
        if (serviceHub.vaultService.queryBy<BasisToken>(unconsumedCriteria).states.isNotEmpty())
            return FlowResult.Error(
                StatusCode.UNCONSUMED_BASIS_TOKENS_EXIST,
                null,
                manawanTokenId.toString()
            )

        val paymentFinderService = serviceHub.cordaService(PaymentFinderService::class.java)
        val scheduledPayments =
            paymentFinderService.findPaymentByTokenIdAndState(manawanTokenId, PaymentState.SCHEDULED)
        if (scheduledPayments.isNotEmpty())
            return FlowResult.Error(
                StatusCode.FLOW_CHECK_FAILURE,
                null,
                "When manawan token is going to be burned. There should not be scheduled payments: $scheduledPayments"
            )
        val inputCriteria = VaultCustomQueryCriteria(
            expression = ManawanSchemaV1.PersistentBasisToken::manawanToken.equal(manawanTokenId),
            status = Vault.StateStatus.CONSUMED
        )
        val inputBasisTokenStates = serviceHub.vaultService.queryBy<BasisToken>(inputCriteria).states

        val session = mutableListOf<FlowSession>()
        session.add(initiateFlow(investorParty))
        lateinit var builder: TransactionBuilder
        try {
            builder = TransactionBuilder(notary)
                .addCommand(ManawanTokenContract.Commands.BurnToken(), listOf(ourIdentity.owningKey))
                .addInputState(currentTokenState)

            val date =
                currentTokenState.state.data.startDate.plusMonths(currentTokenState.state.data.rampUpPeriod.toLong())
            builder.setTimeWindow(TimeWindow.fromOnly(date.atStartOfDay(serviceHub.clock.zone).toInstant()))

            // payout remaining cash value percent
            if (currentTokenState.state.data.cashValue != 0.0 && currentTokenState.state.data.cashValue != null) {
                // only add command to txn if payment state is created
                builder.addCommand(PaymentContract.Commands.IssuePayments(), listOf(ourIdentity.owningKey))
                val originatorCashPercent = 100.0 - currentTokenState.state.data.cashPayoutPercent
                val investorCashDistribution =
                    currentTokenState.state.data.cashValue?.times(currentTokenState.state.data.cashPayoutPercent)
                        ?.times(0.01)
                val originatorCashDistribution =
                    currentTokenState.state.data.cashValue?.times(originatorCashPercent)?.times(0.01)
                // payment for investor
                if (investorCashDistribution!!.compareTo(0.0) > 0) {
                    builder.addOutputState(
                        Payment(
                            sender = currentTokenState.state.data.manawan,
                            receiver = currentTokenState.state.data.investor,
                            id = UUID.randomUUID(),
                            state = PaymentState.SCHEDULED,
                            type = PaymentStatus.CASH_DISTRIBUTION_EOL,
                            tokenId = currentTokenState.state.data.id,
                            fromAccount = manawanAccount.identifier.id,
                            toAccount = investorAccountInfo.identifier.id,
                            scheduledDate = serviceHub.localDate(),
                            scheduledAmount = investorCashDistribution,
                            createdDate = serviceHub.localDate(),
                            updatedDate = serviceHub.localDate(),
                            paidAmount = 0.0
                        )
                    )
                }
                // payment for originator
                if (originatorCashDistribution!!.compareTo(0.0) > 0) {
                    val originatorParty = inputBasisTokenStates.first().state.data.originator
                    val originatorId = inputBasisTokenStates.first().state.data.originatorId

                    builder.addOutputState(
                        Payment(
                            sender = currentTokenState.state.data.manawan,
                            receiver = originatorParty,
                            id = UUID.randomUUID(),
                            state = PaymentState.SCHEDULED,
                            type = PaymentStatus.CASH_DISTRIBUTION_EOL,
                            tokenId = currentTokenState.state.data.id,
                            fromAccount = manawanAccount.identifier.id,
                            toAccount = originatorId,
                            scheduledDate = serviceHub.localDate(),
                            scheduledAmount = originatorCashDistribution,
                            createdDate = serviceHub.localDate(),
                            updatedDate = serviceHub.localDate(),
                            paidAmount = 0.0
                        )
                    )
                    session.add(initiateFlow(originatorParty))
                }
            }
            builder.verify(serviceHub)

            val ptx = serviceHub.signInitialTransaction(builder)
            subFlow(FinalityFlow(ptx, session.toList()))

        } catch (e: Exception) {
            return FlowResult.Error(
                StatusCode.CONTRACT_VERIFICATION_FAILURE,
                e,
                "ManawanTokenContract",
                "BurnManawanToken"
            )
        }
        return FlowResult.Success(manawanTokenId)
    }
}

@InitiatedBy(BurnManawanToken::class)
class BurnManawanTokenResponder(val counterpartySession: FlowSession) : FlowLogic<Unit>() {
    @Suspendable
    override fun call(): Unit {
        logger.info("Running Flow: BurnManawanTokenResponder on " + ourIdentity)
        subFlow(ReceiveFinalityFlow(counterpartySession))
    }
}
