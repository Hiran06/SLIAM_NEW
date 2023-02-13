package com.r3.manawan.cordapp.flows.query

import co.paralleluniverse.fibers.Suspendable
import com.r3.manawan.cordapp.flows.BaseInitiator
import com.r3.manawan.cordapp.flows.FlowResult
import com.r3.manawan.cordapp.flows.StatusCode
import com.r3.manawan.cordapp.services.basistoken.BurnReasonFinderService
import com.r3.manawan.cordapp.states.BurnReason
import net.corda.core.flows.StartableByRPC

@StartableByRPC
class BurnReasonQueryFlow(private val tokenId: String): BaseInitiator<BurnReason?>() {

    @Suspendable
    override fun call(): FlowResult<BurnReason?> {
        val finderService = serviceHub.cordaService(BurnReasonFinderService::class.java)
        val basisToken = finderService.getBurnReasonState(tokenId = tokenId)
        return if(basisToken != null) FlowResult.Success(basisToken)
        else FlowResult.Error(StatusCode.UNKNOWN_BASIS_TOKEN, null)
    }
}