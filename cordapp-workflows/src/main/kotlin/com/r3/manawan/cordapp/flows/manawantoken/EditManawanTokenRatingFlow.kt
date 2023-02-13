package com.r3.manawan.cordapp.flows.manawantoken

import co.paralleluniverse.fibers.Suspendable
import com.r3.manawan.cordapp.contracts.ManawanTokenContract
import com.r3.manawan.cordapp.flows.BaseInitiator
import com.r3.manawan.cordapp.flows.FlowResult
import com.r3.manawan.cordapp.flows.StatusCode
import com.r3.manawan.cordapp.services.manawantoken.ManawanTokenFinderService
import com.r3.manawan.cordapp.states.ManawanToken
import com.r3.manawan.cordapp.states.TokenRating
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
class EditManawanTokenRating(
    val manawanTokenId: UUID,
    val rating: TokenRating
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

        // Copy with new rating
        val outputState = currentTokenState.state.data.copy(
            creditRating = rating.creditRating,
            esgRating = rating.esgRating
        )

        lateinit var builder: TransactionBuilder
        try {
            builder = TransactionBuilder(notary)
                .addCommand(ManawanTokenContract.Commands.EditRating(), listOf(ourIdentity.owningKey))
                .addInputState(currentTokenState)
                .addOutputState(outputState)
            builder.verify(serviceHub)
        } catch (e: Exception) {
            return FlowResult.Error(StatusCode.CONTRACT_VERIFICATION_FAILURE, e, "ManawanTokenContract", "EditRating")
        }

        val ptx = serviceHub.signInitialTransaction(builder)
        val session: FlowSession = initiateFlow(investorAccountInfo.host)
        subFlow(FinalityFlow(ptx, listOf(session)))
        return FlowResult.Success(manawanTokenId)
    }
}

/*
 * Run by the Investor
 */
@InitiatedBy(EditManawanTokenRating::class)
class EditManawanTokenRatingResponder(val counterpartySession: FlowSession) : FlowLogic<Unit>() {
    @Suspendable
    override fun call() {
        logger.info("Running Flow: EditManawanTokenRatingResponder on " + ourIdentity)
        subFlow(ReceiveFinalityFlow(counterpartySession))
    }
}