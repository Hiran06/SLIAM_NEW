package com.r3.manawan.cordapp.flows.manawantoken

import co.paralleluniverse.fibers.Suspendable
import com.r3.manawan.cordapp.flows.BaseInitiator
import com.r3.manawan.cordapp.flows.FlowResult
import com.r3.manawan.cordapp.services.ManawanRepository
import com.r3.manawan.cordapp.states.ManawanToken
import java.util.UUID
import net.corda.core.contracts.StateAndRef
import net.corda.core.flows.InitiatingFlow
import net.corda.core.flows.StartableByRPC

@InitiatingFlow
@StartableByRPC
class CalculateNotionalValueFlow() : BaseInitiator<List<UUID>>() {

    @Suspendable
    override fun call(): FlowResult<List<UUID>> {
        val manawanRepository: ManawanRepository = serviceHub.cordaService(ManawanRepository::class.java)
        val tokens: List<StateAndRef<ManawanToken>> = manawanRepository.findAllApprovedTokens()
        val result = tokens.map { token ->
            subFlow(CalculateNotionalValueManawanTokenFlow(token))
            token.state.data.id
        }
        return FlowResult.Success(result)
    }
}