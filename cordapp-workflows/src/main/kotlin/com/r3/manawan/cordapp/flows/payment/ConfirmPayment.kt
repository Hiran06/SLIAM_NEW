package com.r3.manawan.cordapp.flows.payment

import co.paralleluniverse.fibers.Suspendable
import com.r3.manawan.cordapp.contracts.PaymentContract
import com.r3.manawan.cordapp.flows.BaseInitiator
import com.r3.manawan.cordapp.flows.FlowResult
import com.r3.manawan.cordapp.flows.StatusCode
import com.r3.manawan.cordapp.flows.manawantoken.CalculateNotionalValueManawanTokenFlow
import com.r3.manawan.cordapp.flows.localDate
import com.r3.manawan.cordapp.schema.ManawanSchemaV1
import com.r3.manawan.cordapp.services.ManawanRepository
import com.r3.manawan.cordapp.states.ManawanToken
import com.r3.manawan.cordapp.states.PaymentConfirmation
import com.r3.manawan.cordapp.states.PaymentState
import com.r3.manawan.cordapp.states.PaymentStatus
import java.time.LocalDate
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
import net.corda.core.node.services.Vault
import net.corda.core.node.services.vault.Builder.equal
import net.corda.core.node.services.vault.QueryCriteria
import net.corda.core.transactions.SignedTransaction
import net.corda.core.transactions.TransactionBuilder

//
// Runs on the Manawan node
//
@InitiatingFlow
@StartableByRPC
class ConfirmPayment(private val paymentConfirmation: PaymentConfirmation) : BaseInitiator<UUID>() {

    @Suspendable
    override fun call(): FlowResult<UUID> {
        val notary = serviceHub.networkMapCache.notaryIdentities[0]
        val repository: ManawanRepository = serviceHub.cordaService(ManawanRepository::class.java)
        val payment = repository.findStateAndRefByIdPayment(paymentConfirmation.id)
            ?: return FlowResult.Error(StatusCode.UNKNOWN_PAYMENT, null, paymentConfirmation.id.toString())
        logger.info("Looking up sender party ${payment.state.data.fromAccount}...")
        val (senderAccount, senderParty) = try {
            lookupAccountAndParty(payment.state.data.fromAccount)
        } catch (e: Exception) {
            return FlowResult.Error(StatusCode.UNKNOWN_ACCOUNT, e, payment.state.data.fromAccount.toString())
        }

        logger.info("Looking up receiver party ${payment.state.data.toAccount}...")
        val (_, receiverParty) = try {
            lookupAccountAndParty(payment.state.data.toAccount)
        } catch (e: Exception) {
            return FlowResult.Error(StatusCode.UNKNOWN_ACCOUNT, e, payment.state.data.toAccount.toString())
        }

        val (localParty, otherParty) = if (senderAccount.host.equals(ourIdentity)) {
            log("sender is local party, receiver is remote")
            Pair(senderParty, receiverParty)
        } else {
            log("receiver is local party, sender is remote")
            Pair(receiverParty, senderParty)
        }

        val outPayment = payment.state.data.copy(
            paidDate = paymentConfirmation.paidDate,
            paidAmount = paymentConfirmation.paidAmount,
            confirmedByUsername = paymentConfirmation.confirmedByUsername,
            updatedDate = serviceHub.localDate(),
            state = PaymentState.CONFIRMED,
            paymentLateDays = paymentConfirmation.paymentLateDays
        )

        logger.info("Building transaction...")
        lateinit var builder: TransactionBuilder
        try {
            builder = TransactionBuilder(notary)
                .addCommand(
                    PaymentContract.Commands.ConfirmPayment(),
                    listOf(localParty.owningKey, otherParty.owningKey)
                )
                .addInputState(payment)
                .addOutputState(outPayment)
            builder.verify(serviceHub)
        } catch (e: Exception) {
            e.printStackTrace()
            return FlowResult.Error(
                StatusCode.CONTRACT_VERIFICATION_FAILURE,
                e,
                "PaymentContract", "ConfirmPayment"
            )
        }

        logger.info("Signing transaction...")
        val partiallySignedTx =
            serviceHub.signInitialTransaction(builder, listOf(localParty.owningKey, ourIdentity.owningKey))
        val session = initiateFlow(otherParty)

        logger.info("Requesting sigs...")
        val fullySignedTx = subFlow(CollectSignaturesFlow(partiallySignedTx, listOf(session)))

        logger.info("Finalising...")
        subFlow(FinalityFlow(fullySignedTx, listOf(session)))

        return FlowResult.Success(outPayment.id)
    }
}

@Suppress("UNUSED")
@InitiatedBy(ConfirmPayment::class)
class ConfirmPaymentResponder(val counterpartySession: FlowSession) : FlowLogic<SignedTransaction>() {

    @Suspendable
    override fun call(): SignedTransaction {
        logger.info("Running Flow: ConfirmPaymentResponder on $ourIdentity")

        val signTransactionFlow = object : SignTransactionFlow(counterpartySession) {
            override fun checkTransaction(stx: SignedTransaction) = requireThat {
                //Addition checks
            }
        }
        subFlow(signTransactionFlow)
        return subFlow(ReceiveFinalityFlow(counterpartySession))
    }
}