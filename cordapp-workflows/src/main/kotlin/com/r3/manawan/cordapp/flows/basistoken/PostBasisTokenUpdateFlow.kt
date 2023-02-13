package com.r3.manawan.cordapp.flows.basistoken

import co.paralleluniverse.fibers.Suspendable
import com.r3.manawan.cordapp.contracts.BasisTokenContract
import com.r3.manawan.cordapp.flows.BaseInitiator
import com.r3.manawan.cordapp.flows.FlowResult
import com.r3.manawan.cordapp.flows.StatusCode
import com.r3.manawan.cordapp.flows.manawantoken.UpdateManawanTokenAnalytics
import com.r3.manawan.cordapp.flows.localDate
import com.r3.manawan.cordapp.flows.payment.BurnLeasingPayments
import com.r3.manawan.cordapp.flows.payment.ConfirmPayment
import com.r3.manawan.cordapp.schema.ManawanSchemaV1
import com.r3.manawan.cordapp.services.ManawanRepository
import com.r3.manawan.cordapp.services.basistoken.BasisTokenFinderService
import com.r3.manawan.cordapp.states.BasisToken
import com.r3.manawan.cordapp.states.BasisTokenUpdate
import com.r3.manawan.cordapp.states.BurnReasons
import com.r3.manawan.cordapp.states.Currencies.Companion.EUR
import com.r3.manawan.cordapp.states.Payment
import com.r3.manawan.cordapp.states.PaymentConfirmation
import com.r3.manawan.cordapp.states.PaymentStateStatus
import com.r3.manawan.cordapp.util.Parties
import java.math.RoundingMode
import java.time.LocalDate
import java.util.Optional
import java.util.UUID
import net.corda.core.contracts.Amount
import net.corda.core.contracts.StateAndRef
import net.corda.core.flows.CollectSignaturesFlow
import net.corda.core.flows.FinalityFlow
import net.corda.core.flows.FlowLogic
import net.corda.core.flows.FlowSession
import net.corda.core.flows.InitiatedBy
import net.corda.core.flows.InitiatingFlow
import net.corda.core.flows.ReceiveFinalityFlow
import net.corda.core.flows.StartableByRPC
import net.corda.core.flows.StartableByService
import net.corda.core.node.services.Vault
import net.corda.core.node.services.vault.QueryCriteria
import net.corda.core.node.services.vault.builder
import net.corda.core.transactions.TransactionBuilder
import net.corda.core.utilities.ProgressTracker
import net.corda.core.utilities.ProgressTracker.Step

@InitiatingFlow
@StartableByRPC
@StartableByService
class PostBasisTokenUpdateInitiator(
    val originatorAccountId: UUID,
    val basisTokenId: UUID,
    val basisTokenUpdate: BasisTokenUpdate,
    val updateDate: LocalDate? = null
) : BaseInitiator<Optional<BurnReasons>>() {

    companion object {
        object EXTRACTING_VAULT_STATES : Step("Extracting states from the vault.")
        object TX_BUILDING : Step("Building a transaction.")
        object TX_SIGNING : Step("Signing a transaction.")
        object SIGS_GATHERING : Step("Gathering a transaction's signatures.")
        object FINALISATION : Step("Finalising a transaction.")

        fun tracker() = ProgressTracker(
            EXTRACTING_VAULT_STATES,
            TX_BUILDING,
            TX_SIGNING,
            SIGS_GATHERING,
            FINALISATION
        )
    }

    override val progressTracker = tracker()

    @Suspendable
    override fun call(): FlowResult<Optional<BurnReasons>> {
        logger.info("Running flow PostBasisTokenUpdateInitiator for token $basisTokenId")
        val notary = serviceHub.networkMapCache.notaryIdentities[0]
        val manawanRepository: ManawanRepository = serviceHub.cordaService(ManawanRepository::class.java)
        val basisTokenFinderService = serviceHub.cordaService(BasisTokenFinderService::class.java)

        progressTracker.currentStep = EXTRACTING_VAULT_STATES

        // Look up the originator party
        val (originatorAccountInfo, originatorParty) = try {
            lookupAccountAndParty(originatorAccountId)
        } catch (e: Exception) {
            return FlowResult.Error(StatusCode.UNKNOWN_ACCOUNT, e, originatorAccountId.toString())
        }
        logger.info("originatorParty: $originatorParty")

        // Look up the Manawan account
        val (manawanAccountInfo, manawanParty) = try {
            lookupAccountAndParty(Parties.manawan, Parties.manawan.partyName)
        } catch (e: Exception) {
            return FlowResult.Error(StatusCode.UNKNOWN_ACCOUNT, e, Parties.manawan.partyName)
        }
        logger.info("manawanParty: $manawanParty")

        // Find the BasisToken input state with the correct id
        lateinit var inputBasisTokenState: StateAndRef<BasisToken>
        try {
            val inputCriteria = QueryCriteria.VaultCustomQueryCriteria(builder {
                ManawanSchemaV1.PersistentBasisToken::uuid.equal(basisTokenId, true)
            }).and(QueryCriteria.VaultQueryCriteria(Vault.StateStatus.UNCONSUMED))

            inputBasisTokenState = serviceHub.vaultService.queryBy(BasisToken::class.java, inputCriteria).states.get(0)
        } catch (e: Exception) {
            logger.warn("Unable to find BasisToken with id $basisTokenId")
            return FlowResult.Error(StatusCode.UNKNOWN_BASIS_TOKEN, e, basisTokenId.toString())
        }

        // Mutate the BasisToken state
        val updateAmount = Amount.fromDecimal(basisTokenUpdate.paymentAmount, EUR, RoundingMode.HALF_UP)
        val paymentStateStatus =
            if (basisTokenUpdate.paymentLateDays > 0)
                manawanRepository.findAllLatePaymentsByTokenId(basisTokenId, basisTokenUpdate.paymentLateDays)
                    .getPaymentStateStatus()
            else manawanRepository.findAllLatePaymentsByTokenId(basisTokenId).getPaymentStateStatus()
        val outputBasisTokenState =
            inputBasisTokenState.state.data.postUpdate(updateAmount).copy(
                paymentStateStatus = paymentStateStatus,
                updatedDate = serviceHub.localDate()
            )

        progressTracker.currentStep = TX_BUILDING
        lateinit var builder: TransactionBuilder
        try {
            builder = TransactionBuilder(notary)
                .addCommand(
                    BasisTokenContract.Commands.PostUpdate(),
                    listOf(originatorParty.owningKey, ourIdentity.owningKey)
                )
                .addInputState(inputBasisTokenState)
                .addOutputState(outputBasisTokenState)
            builder.verify(serviceHub)
        } catch (e: Exception) {
            return FlowResult.Error(StatusCode.CONTRACT_VERIFICATION_FAILURE, e, "BasisTokenContract", "Match")
        }

        progressTracker.currentStep = TX_SIGNING
        val ptx = serviceHub.signInitialTransaction(builder, listOf(originatorParty.owningKey, ourIdentity.owningKey))

        progressTracker.currentStep = SIGS_GATHERING
        val session: FlowSession = initiateFlow(manawanParty)

        val fullySignedTx = subFlow(CollectSignaturesFlow(ptx, listOf(session)))

        progressTracker.currentStep = FINALISATION
        subFlow(FinalityFlow(fullySignedTx, listOf(session)))

        // Share with Manawan node
        subFlow(SyncBasisToken(outputBasisTokenState.id, manawanAccountInfo.host))
        if (basisTokenUpdate.earlyTermination == false) {
            val payment = basisTokenFinderService.findOldestScheduledPaymentById(basisTokenId)!!.state.data
            subFlow(
                ConfirmPayment(
                    PaymentConfirmation(
                        id = payment.id,
                        paidDate = updateDate ?: serviceHub.localDate(),
                        paidAmount = basisTokenUpdate.paymentAmount.toDouble(),
                        confirmedByUsername = originatorAccountInfo.name,
                        paymentLateDays = basisTokenUpdate.paymentLateDays
                    )
                )
            )
        }

        val numberOfPayments = basisTokenFinderService.findNumberOfOutstandingPayments(basisTokenId)

        // Burn Tokens at the end of life and update Manawan Token
        if (numberOfPayments == 0) {
            logger.info("Initiating Basis Token Burn Flow after last payment is confirmed")

            subFlow(BurnBasisTokenFlow(basisTokenId, BurnReasons.EndOfLife))
            return FlowResult.Success(Optional.of(BurnReasons.EndOfLife))
        }

        logger.info("PostBasisTokenUpdateInitiator flow complete.")
        return FlowResult.Success(Optional.empty())
    }

    private fun List<StateAndRef<Payment>>.getPaymentStateStatus(): PaymentStateStatus =
        when (size) {
            0    -> PaymentStateStatus.GREEN
            1    -> PaymentStateStatus.YELLOW
            else -> PaymentStateStatus.RED
        }

}

/*
 * Run by the Originator
 */
@InitiatedBy(PostBasisTokenUpdateInitiator::class)
class PostBasisTokenUpdateResponder(val counterpartySession: FlowSession) : FlowLogic<Unit>() {
    @Suspendable
    override fun call() {
        logger.info("Running Flow: PostBasisTokenUpdateResponder on " + ourIdentity)
        subFlow(ReceiveFinalityFlow(counterpartySession))
    }
}

