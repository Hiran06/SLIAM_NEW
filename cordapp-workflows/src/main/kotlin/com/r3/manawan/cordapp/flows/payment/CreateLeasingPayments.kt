package com.r3.manawan.cordapp.flows.payment

import co.paralleluniverse.fibers.Suspendable
import com.r3.corda.lib.accounts.workflows.flows.ReceiveStateAndSyncAccounts
import com.r3.corda.lib.accounts.workflows.flows.ShareStateAndSyncAccounts
import com.r3.manawan.cordapp.contracts.PaymentContract
import com.r3.manawan.cordapp.flows.BaseInitiator
import com.r3.manawan.cordapp.flows.FlowResult
import com.r3.manawan.cordapp.flows.StatusCode
import com.r3.manawan.cordapp.flows.addOutputStates
import com.r3.manawan.cordapp.flows.localDate
import com.r3.manawan.cordapp.services.CalculateLeasingPaymentsService
import com.r3.manawan.cordapp.states.ManawanToken
import com.r3.manawan.cordapp.states.Payment
import com.r3.manawan.cordapp.states.PaymentData
import com.r3.manawan.cordapp.util.Parties
import java.lang.NullPointerException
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
import net.corda.core.identity.AbstractParty
import net.corda.core.transactions.SignedTransaction
import net.corda.core.transactions.TransactionBuilder

@InitiatingFlow
@StartableByRPC
class CreateLeasingPayments(val originatorId: UUID, val tokenUpdateDate: LocalDate? = null) :
    BaseInitiator<List<UUID>>() {

    @Suspendable
    override fun call(): FlowResult<List<UUID>> {

        val notary = serviceHub.networkMapCache.notaryIdentities[0]

        logger.info("Looking up receiver account ...")
        val (_, receiverParty) = try {
            lookupAccountAndParty(originatorId)
        } catch (e: Exception) {
            return FlowResult.Error(StatusCode.UNKNOWN_ACCOUNT, e)
        }

        logger.info("Looking up Manawan account ...")
        val (manawanAccount, manawanParty) = try {
            lookupAccountAndParty(Parties.manawan, Parties.manawan.partyName)
        } catch (e: Exception) {
            e.printStackTrace()
            return FlowResult.Error(StatusCode.UNKNOWN_ACCOUNT, e, Parties.manawan.partyName)
        }

        val paymentService = serviceHub.cordaService(CalculateLeasingPaymentsService::class.java)
        val payments: List<PaymentData>
        try {
            payments = paymentService.calculatePerManawanTokenAndOriginator(
                manawanAccount.identifier.id,
                originatorId,
                tokenUpdateDate ?: serviceHub.localDate()
            )
        } catch (ex: NullPointerException) {
            return FlowResult.Success(result = listOf())
        }
        if (payments.isEmpty())
            return FlowResult.Success(result = listOf())

        val outStates = payments.toOutputStates(receiverParty, manawanParty)

        logger.info("Building transaction...")
        lateinit var builder: TransactionBuilder
        try {
            builder = TransactionBuilder(notary)
                .addCommand(
                    PaymentContract.Commands.IssuePayments(),
                    listOf(receiverParty.owningKey, manawanParty.owningKey)
                )
                .addOutputStates(outStates)
            builder.verify(serviceHub)
        } catch (e: Exception) {
            e.printStackTrace()
            return FlowResult.Error(
                StatusCode.CONTRACT_VERIFICATION_FAILURE,
                e,
                "PaymentContract", "CreateLeasingPayments"
            )
        }

        logger.info("Signing transaction...")
        val partiallySignedTx =
            serviceHub.signInitialTransaction(builder, listOf(receiverParty.owningKey, ourIdentity.owningKey))

        val session = initiateFlow(manawanParty)

        logger.info("Requesting sigs...")
        val fullySignedTx = subFlow(CollectSignaturesFlow(partiallySignedTx, listOf(session)))

        logger.info("Finalising...")
        val tx = subFlow(FinalityFlow(fullySignedTx, listOf(session)))

        tx.tx.outRefsOfType<Payment>().forEach {
            subFlow(ShareStateAndSyncAccounts(it, manawanAccount.host))
        }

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
                updatedDate = updatedDate
            )
        }
    }
}

@Suppress("UNUSED")
@InitiatedBy(CreateLeasingPayments::class)
class CreateLeasingPaymentsResponder(val counterpartySession: FlowSession) : FlowLogic<SignedTransaction>() {

    @Suspendable
    override fun call(): SignedTransaction {
        logger.info("Running Flow: CreateLeasingPaymentsResponder on $ourIdentity")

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