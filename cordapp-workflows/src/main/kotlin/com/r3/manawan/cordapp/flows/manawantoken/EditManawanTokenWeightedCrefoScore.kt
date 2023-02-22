package com.r3.manawan.cordapp.flows.manawantoken

import co.paralleluniverse.fibers.Suspendable
import com.r3.manawan.cordapp.contracts.ManawanTokenContract
import com.r3.manawan.cordapp.flows.BaseInitiator
import com.r3.manawan.cordapp.flows.FlowResult
import com.r3.manawan.cordapp.flows.StatusCode
import com.r3.manawan.cordapp.flows.localDate
import com.r3.manawan.cordapp.services.manawantoken.ManawanTokenAnalyticsService
import com.r3.manawan.cordapp.states.ManawanToken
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
import net.corda.core.transactions.TransactionBuilder

@InitiatingFlow
@StartableByRPC
class EditManawanTokenWeightedCrefoScore(
    private val stateAndRef: StateAndRef<ManawanToken>
) : BaseInitiator<UUID?>() {

    @Suspendable
    override fun call(): FlowResult<UUID?> {
        val notary = serviceHub.networkMapCache.notaryIdentities[0]
        val inputState = stateAndRef.state.data
        val tokenAnalyticsService = serviceHub.cordaService(ManawanTokenAnalyticsService::class.java)

        val (investorAccountInfo, _) = try {
            lookupAccountAndParty(Parties.INVESTOR, inputState.investorName)
        } catch (e: Exception) {
            return FlowResult.Error(StatusCode.UNKNOWN_ACCOUNT, e, inputState.investorName)
        }

        val weightedCrefoScore = tokenAnalyticsService.calculateAverageWeightedCrefo(inputState.id)
        // If weightedCrefoScore is 0.0 no need to update the state
        if (weightedCrefoScore == inputState.weightedCrefoScore) return FlowResult.Success(null)

        val outputState = inputState.copy(
            weightedCrefoScore = weightedCrefoScore,
            updatedDate = serviceHub.localDate()
        )

        lateinit var builder: TransactionBuilder
        try {
            builder = TransactionBuilder(notary)
                .addCommand(ManawanTokenContract.Commands.EditWeightedCrefoScore(), listOf(ourIdentity.owningKey))
                .addInputState(stateAndRef)
                .addOutputState(outputState)
            builder.verify(serviceHub)
        } catch (e: Exception) {
            return FlowResult.Error(
                StatusCode.CONTRACT_VERIFICATION_FAILURE,
                e,
                "ManawanTokenContract",
                "EditWeightedCrefoScore"
            )
        }

        val ptx = serviceHub.signInitialTransaction(builder)
        val session: FlowSession = initiateFlow(investorAccountInfo.host)
        subFlow(FinalityFlow(ptx, listOf(session)))
        return FlowResult.Success(outputState.id)
    }

}

@Suppress("UNUSED")
@InitiatedBy(EditManawanTokenWeightedCrefoScore::class)
class EditManawanTokenWeightedCrefoScoreResponder(val counterpartySession: FlowSession) : FlowLogic<Unit>() {
    @Suspendable
    override fun call() {
        logger.info("Running Flow: EditManawanTokenWeightedCrefoScoreResponder on " + ourIdentity)
        subFlow(ReceiveFinalityFlow(counterpartySession))
    }
}