package com.r3.ncr.cordapp.flows.query

import co.paralleluniverse.fibers.Suspendable
import com.r3.ncr.cordapp.flows.FlowResult
import com.r3.ncr.cordapp.flows.StatusCode
import com.r3.ncr.cordapp.services.contract.ContractFinderService
import com.r3.ncr.cordapp.states.contract.ContractState
import net.corda.core.flows.FlowLogic
import net.corda.core.flows.StartableByRPC

object ContractQueryFlows{
    @StartableByRPC
    class ContractQueryFlows(private val contractId: String): FlowLogic<FlowResult<ContractState?>>() {

        @Suspendable
        override fun call(): FlowResult<ContractState?> {
            val finderService = serviceHub.cordaService(ContractFinderService::class.java)
            val contract: ContractState? = finderService.getContractState(contractId = contractId)
            return if(contract != null) FlowResult.Success(contract)
            else FlowResult.Error(StatusCode.NO_SUCH_ASSET, null)
        }
    }
}
