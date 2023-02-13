package com.r3.manawan.cordapp.flows.payment

import co.paralleluniverse.fibers.Suspendable
import com.r3.manawan.cordapp.flows.BaseInitiator
import com.r3.manawan.cordapp.flows.FlowResult
import com.r3.manawan.cordapp.flows.manawantoken.CalculateNotionalValueManawanTokenFlow
import com.r3.manawan.cordapp.services.ManawanRepository
import com.r3.manawan.cordapp.states.ManawanToken
import java.util.UUID
import net.corda.core.contracts.StateAndRef
import net.corda.core.flows.InitiatingFlow
import net.corda.core.flows.StartableByRPC

@InitiatingFlow
@StartableByRPC
class CreateCouponPaymentsFlow : BaseInitiator<List<UUID>>() {

    @Suspendable
    override fun call(): FlowResult<List<UUID>> {
        val manawanRepository: ManawanRepository = serviceHub.cordaService(ManawanRepository::class.java)
        val tokens: List<StateAndRef<ManawanToken>> = manawanRepository.findAllApprovedTokens()
        val result = mutableListOf<UUID>()
        tokens.forEach {
            if(it.state.data.notionalValue != 0.0) {
                subFlow(CreateCouponPaymentsManawanToken(it.state.data))
                result.add(it.state.data.id)
            }
        }
        return FlowResult.Success(result)
    }
}