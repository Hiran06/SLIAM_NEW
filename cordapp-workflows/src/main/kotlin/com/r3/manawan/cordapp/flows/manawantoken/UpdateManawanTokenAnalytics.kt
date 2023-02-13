package com.r3.manawan.cordapp.flows.manawantoken

import co.paralleluniverse.fibers.Suspendable
import com.r3.manawan.cordapp.flows.BaseInitiator
import com.r3.manawan.cordapp.flows.FlowResult
import com.r3.manawan.cordapp.services.ManawanRepository
import com.r3.manawan.cordapp.services.manawantoken.ManawanTokenFinderService
import com.r3.manawan.cordapp.states.ManawanToken
import java.util.UUID
import net.corda.core.contracts.StateAndRef
import net.corda.core.flows.InitiatingFlow
import net.corda.core.flows.StartableByRPC

@InitiatingFlow
@StartableByRPC
class UpdateManawanTokenAnalytics : BaseInitiator<List<UUID>>() {

    @Suspendable
    override fun call(): FlowResult<List<UUID>> {
        val manawanRepository: ManawanRepository = serviceHub.cordaService(ManawanRepository::class.java)
        val manawanFinderService = serviceHub.cordaService(ManawanTokenFinderService::class.java)
        val tokens: List<StateAndRef<ManawanToken>> = manawanRepository.findAllStateAndRefForManawanToken()
        val result = tokens.map { token ->
            subFlow(EditManawanTokenWeightedCrefoScore(token))
            val stateAndRef = manawanFinderService.findStateAndRefById(token.state.data.id)
            subFlow(CalculateCashValueManawanTokenFlow(stateAndRef))
            token.state.data.id
        }
        return FlowResult.Success(result)
    }
}