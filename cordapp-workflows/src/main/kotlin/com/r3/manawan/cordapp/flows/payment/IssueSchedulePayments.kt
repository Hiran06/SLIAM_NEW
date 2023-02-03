package com.r3.manawan.cordapp.flows.payment

import co.paralleluniverse.fibers.Suspendable
import com.r3.corda.lib.accounts.workflows.flows.ReceiveStateAndSyncAccounts
import com.r3.corda.lib.accounts.workflows.flows.ShareStateAndSyncAccounts
import com.r3.corda.lib.ci.workflows.SyncKeyMappingFlow
import com.r3.corda.lib.ci.workflows.SyncKeyMappingFlowHandler
import com.r3.manawan.cordapp.contracts.PaymentContract
import com.r3.manawan.cordapp.flows.BaseInitiator
import com.r3.manawan.cordapp.flows.FlowResult
import com.r3.manawan.cordapp.flows.StatusCode
import com.r3.manawan.cordapp.flows.addOutputStates
import com.r3.manawan.cordapp.states.Payment
import com.r3.manawan.cordapp.states.PaymentData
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
import net.corda.core.identity.AbstractParty
import net.corda.core.identity.Party
import net.corda.core.transactions.SignedTransaction
import net.corda.core.transactions.TransactionBuilder

@InitiatingFlow
@StartableByRPC
class IssueSchedulePayments(private val payments: List<PaymentData>) : BaseInitiator<List<UUID>>() {

    @Suspendable
    override fun call(): FlowResult<List<UUID>> {

        val notary = serviceHub.networkMapCache.notaryIdentities[0]
        val payment = payments.firstOrNull() ?: return FlowResult.Error(StatusCode.LIST_IS_EMPTY, null)

        log("Creating ${payments.size} payments of type ${payment.type} from ${payment.fromAccount} to ${payment.toAccount}")

        log("Looking up sender party ${payment.fromAccount}...")
        val (senderAccount, senderParty) = try {
            lookupAccountAndParty(payment.fromAccount)
        } catch (e: Exception) {
            return FlowResult.Error(StatusCode.UNKNOWN_ACCOUNT, e, payment.fromAccount.toString())
        }

        log("Looking up receiver party ${payment.toAccount}...")
        val (_, receiverParty) = try {
            lookupAccountAndParty(payment.toAccount)
        } catch (e: Exception) {
            return FlowResult.Error(StatusCode.UNKNOWN_ACCOUNT, e, payment.toAccount.toString())
        }

         val (localParty, otherParty) = if (senderAccount.host.equals(ourIdentity)) {
            log("sender is local party, receiver is remote")
            Pair(senderParty, receiverParty)
        } else {
            log("receiver is local party, sender is remote")
            Pair(receiverParty, senderParty)
        }

        val session = initiateFlow(otherParty)

        subFlow(SyncKeyMappingFlow(session, listOf(senderParty, receiverParty)))

        val outStates = payments.toOutputStates(senderParty, receiverParty)

        log("Building transaction...")
        lateinit var builder: TransactionBuilder
        try {
            builder = TransactionBuilder(notary)
                .addCommand(
                    PaymentContract.Commands.IssuePayments(),
                    listOf(localParty.owningKey, otherParty.owningKey)
                )
                .addOutputStates(outStates)
            builder.verify(serviceHub)
        } catch (e: Exception) {
            e.printStackTrace()
            return FlowResult.Error(
                StatusCode.CONTRACT_VERIFICATION_FAILURE,
                e,
                "PaymentContract", "IssuePayments"
            )
        }

        log("Signing transaction...")
        val partiallySignedTx =
            serviceHub.signInitialTransaction(builder, listOf(localParty.owningKey, ourIdentity.owningKey))

        log("Requesting sigs...")
        val fullySignedTx = subFlow(CollectSignaturesFlow(partiallySignedTx, listOf(session)))

        log("Finalising...")
        subFlow(FinalityFlow(fullySignedTx, listOf(session)))

        return FlowResult.Success(outStates.map { it.id })
    }

    private fun List<PaymentData>.toOutputStates(
        senderParty: AbstractParty,
        receiverParty: AbstractParty
    ) = map {
        with(it) {
            Payment(
                sender = senderParty,
                receiver = receiverParty,
                id = id ?: UUID.randomUUID(),
                state = state,
                type = type,
                tokenId = tokenId,
                fromAccount = fromAccount,
                toAccount = toAccount,
                scheduledDate = scheduledDate,
                scheduledAmount = scheduledAmount,
                paidDate = paidDate,
                paidAmount = paidAmount,
                confirmedByUsername = confirmedByUsername,
                createdDate = createdDate,
                updatedDate = updatedDate,
                investmentId = investmentId
            )
        }
    }
}

@Suppress("UNUSED")
@InitiatedBy(IssueSchedulePayments::class)
class IssueSchedulePaymentsResponder(val counterpartySession: FlowSession) : FlowLogic<SignedTransaction>() {

    @Suspendable
    override fun call(): SignedTransaction {
        logger.info("Running Flow: IssueSchedulePaymentsResponder on $ourIdentity")

        subFlow(SyncKeyMappingFlowHandler(counterpartySession))

        val signTransactionFlow = object : SignTransactionFlow(counterpartySession) {
            override fun checkTransaction(stx: SignedTransaction) = requireThat {
                //Addition checks
            }
        }
        subFlow(signTransactionFlow)
        val tx = subFlow(ReceiveFinalityFlow(counterpartySession))
        ReceiveStateAndSyncAccounts(counterpartySession)
        return tx
    }
}
