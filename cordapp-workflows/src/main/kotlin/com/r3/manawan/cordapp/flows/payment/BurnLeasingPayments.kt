package com.r3.manawan.cordapp.flows.payment

import co.paralleluniverse.fibers.Suspendable
import com.r3.manawan.cordapp.contracts.PaymentContract
import com.r3.manawan.cordapp.flows.BaseInitiator
import com.r3.manawan.cordapp.flows.FlowResult
import com.r3.manawan.cordapp.flows.StatusCode
import com.r3.manawan.cordapp.flows.addInputStates
import com.r3.manawan.cordapp.flows.addReferenceStates
import com.r3.manawan.cordapp.schema.ManawanSchemaV1
import com.r3.manawan.cordapp.services.basistoken.BasisTokenFinderService
import com.r3.manawan.cordapp.states.BurnReason
import com.r3.manawan.cordapp.states.BurnReasons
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
import net.corda.core.node.services.Vault
import net.corda.core.node.services.vault.QueryCriteria
import net.corda.core.node.services.vault.builder
import net.corda.core.transactions.TransactionBuilder

@InitiatingFlow
@StartableByRPC
class BurnLeasingPayments(
    val basisTokenId: UUID
) : BaseInitiator<UUID>() {

    @Suspendable
    override fun call(): FlowResult<UUID> {
        log("BurnLeasingPayments with basisTokenId $basisTokenId")
        val notary = serviceHub.networkMapCache.notaryIdentities[0]
        val finderService: BasisTokenFinderService = serviceHub.cordaService(BasisTokenFinderService::class.java)

        lateinit var burnReasonStateAndRef: List<StateAndRef<BurnReason>>
        val inputCriteria = QueryCriteria.VaultCustomQueryCriteria(builder {
            ManawanSchemaV1.PersistentBurnReason::basisTokenId.equal(basisTokenId, true)
        }).and(QueryCriteria.VaultCustomQueryCriteria(builder {
            ManawanSchemaV1.PersistentBurnReason::burnReason.equal(BurnReasons.EarlyRepayment)
        }).or(QueryCriteria.VaultCustomQueryCriteria(builder {
            ManawanSchemaV1.PersistentBurnReason::burnReason.equal(BurnReasons.Default)
        }))).and(QueryCriteria.VaultQueryCriteria(Vault.StateStatus.UNCONSUMED))
        burnReasonStateAndRef = serviceHub.vaultService.queryBy(BurnReason::class.java, inputCriteria).states

        val payments = finderService.findScheduledLeasingPaymentsById(basisTokenId)

        log("Found outstanding leasing payments $payments for basisTokenId $basisTokenId")

        log("Looking up Manawan account ...")
        val (manawanAccount, _) = try {
            lookupAccountAndParty(Parties.manawan, Parties.manawan.partyName)
        } catch (e: Exception) {
            e.printStackTrace()
            return FlowResult.Error(StatusCode.UNKNOWN_ACCOUNT, e, Parties.manawan.partyName)
        }

        lateinit var builder: TransactionBuilder
        try {
            builder = TransactionBuilder(notary)
                .addCommand(PaymentContract.Commands.BurnLeasingPayments(), listOf(ourIdentity.owningKey))
                .addInputStates(payments)
                .addReferenceStates(burnReasonStateAndRef)
            builder.verify(serviceHub)
        } catch (e: Exception) {
            return FlowResult.Error(
                StatusCode.CONTRACT_VERIFICATION_FAILURE,
                e,
                "ManawanTokenContract",
                "BurnManawanToken"
            )
        }

        val ptx = serviceHub.signInitialTransaction(builder)
        val session = initiateFlow(manawanAccount.host)
        subFlow(FinalityFlow(ptx, listOf(session)))
        return FlowResult.Success(basisTokenId)

    }
}

@InitiatedBy(BurnLeasingPayments::class)
class BurnLeasingPaymentsResponder(val counterpartySession: FlowSession) : FlowLogic<Unit>() {
    @Suspendable
    override fun call(): Unit {
        logger.info("Running Flow: BurnLeasingPaymentsResponder on " + ourIdentity)
        subFlow(ReceiveFinalityFlow(counterpartySession))
    }
}
