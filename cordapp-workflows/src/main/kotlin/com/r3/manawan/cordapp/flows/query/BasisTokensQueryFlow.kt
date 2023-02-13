package com.r3.manawan.cordapp.flows.query

import co.paralleluniverse.fibers.Suspendable
import com.r3.manawan.cordapp.flows.BaseInitiator
import com.r3.manawan.cordapp.flows.FlowResult
import com.r3.manawan.cordapp.flows.StatusCode
import com.r3.manawan.cordapp.services.basistoken.BasisTokenFinderService
import com.r3.manawan.cordapp.states.BasisToken
import net.corda.core.flows.StartableByRPC

@StartableByRPC
class BasisTokensQueryFlow(private val ledgerId: String): BaseInitiator<BasisToken?>() {

    @Suspendable
    override fun call(): FlowResult<BasisToken?> {
        val finderService = serviceHub.cordaService(BasisTokenFinderService::class.java)
        val basisToken = finderService.getBasisTokenState(ledgerId = ledgerId)
        return if(basisToken != null) FlowResult.Success(basisToken)
        else FlowResult.Error(StatusCode.UNKNOWN_BASIS_TOKEN, null)
    }
}