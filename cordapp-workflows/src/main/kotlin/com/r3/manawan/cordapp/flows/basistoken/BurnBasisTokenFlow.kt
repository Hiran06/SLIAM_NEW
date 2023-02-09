package com.r3.manawan.cordapp.flows.basistoken

import co.paralleluniverse.fibers.Suspendable
import com.r3.manawan.cordapp.contracts.BasisTokenContract
import com.r3.manawan.cordapp.contracts.BurnReasonContract
import com.r3.manawan.cordapp.flows.BaseInitiator
import com.r3.manawan.cordapp.flows.FlowResult
import com.r3.manawan.cordapp.flows.StatusCode
import com.r3.manawan.cordapp.services.ManawanRepository
import com.r3.manawan.cordapp.services.basistoken.BasisTokenFinderService
import com.r3.manawan.cordapp.states.BurnReason
import com.r3.manawan.cordapp.states.BurnReasons
import com.r3.manawan.cordapp.util.Parties
import java.util.UUID
import net.corda.core.flows.FinalityFlow
import net.corda.core.flows.FlowLogic
import net.corda.core.flows.FlowSession
import net.corda.core.flows.InitiatedBy
import net.corda.core.flows.InitiatingFlow
import net.corda.core.flows.ReceiveFinalityFlow
import net.corda.core.flows.StartableByRPC
import net.corda.core.transactions.TransactionBuilder

@InitiatingFlow
@StartableByRPC
class BurnBasisTokenFlow(
    private val basisTokenId: UUID,
    private val burnReason: BurnReasons
) : BaseInitiator<UUID>() {

    @Suspendable
    override fun call(): FlowResult<UUID> {
        logger.info("Running Flow: BurnBasisTokenFlow on " + ourIdentity)

        val notary = serviceHub.networkMapCache.notaryIdentities[0]
        val finderService: BasisTokenFinderService = serviceHub.cordaService(BasisTokenFinderService::class.java)
        val repository = serviceHub.cordaService(ManawanRepository::class.java)

        val outstandingPayments = finderService.findNumberOfOutstandingPayments(basisTokenId)
        if (burnReason == BurnReasons.EndOfLife && outstandingPayments > 0)
            return FlowResult.Error(
                StatusCode.UNKNOWN_BASIS_TOKEN,
                null,
                "Token has outstanding payments $basisTokenId"
            )

        // Find the BasisToken input state with the correct id
        val inputBasisTokenState = repository.findStateAndRefByIdBasisToken(basisTokenId)
            ?: return FlowResult.Error(StatusCode.UNKNOWN_BASIS_TOKEN, null, basisTokenId.toString())

        val reason = BurnReason(
            sender = ourIdentity,
            receiver = inputBasisTokenState.state.data.originator,
            id = UUID.randomUUID(),
            burnReason = burnReason,
            basisTokenId = basisTokenId,
            linkedManawanTokenId = inputBasisTokenState.state.data.manawanTokenId
        )

        // Look up the Manawan account
        val (_, manawanParty) = try {
            lookupAccountAndParty(Parties.manawan, Parties.manawan.partyName)
        } catch (e: Exception) {
            return FlowResult.Error(StatusCode.UNKNOWN_ACCOUNT, e, Parties.manawan.partyName)
        }
        logger.info("manawanParty: $manawanParty")

        lateinit var builder: TransactionBuilder
        try {
            builder = TransactionBuilder(notary)
                .addCommand(BasisTokenContract.Commands.BurnToken(), listOf(ourIdentity.owningKey))
                .addInputState(inputBasisTokenState)
                .addCommand(BurnReasonContract.Commands.Issue(), listOf(ourIdentity.owningKey))
                .addOutputState(reason)
            builder.verify(serviceHub)
        } catch (e: Exception) {
            return FlowResult.Error(StatusCode.CONTRACT_VERIFICATION_FAILURE, e, "BasisTokenContract", "Match")
        }

        val ptx = serviceHub.signInitialTransaction(builder)
        val session: FlowSession = initiateFlow(manawanParty)

        subFlow(FinalityFlow(ptx, listOf(session)))
        return FlowResult.Success(basisTokenId)
    }
}

@InitiatedBy(BurnBasisTokenFlow::class)
class BurnBasisTokenResponder(val counterpartySession: FlowSession) : FlowLogic<Unit>() {
    @Suspendable
    override fun call(): Unit {
        logger.info("Running Flow: BurnBasisTokenResponder on " + ourIdentity)
        subFlow(ReceiveFinalityFlow(counterpartySession))
    }
}
