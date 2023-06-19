package com.r3.ncr.cordapp.flows.query

import co.paralleluniverse.fibers.Suspendable
import com.r3.ncr.cordapp.flows.FlowResult
import com.r3.ncr.cordapp.flows.StatusCode
import com.r3.ncr.cordapp.services.asset.AssetFinderService
import com.r3.ncr.cordapp.services.contract.ContractFinderService
import com.r3.ncr.cordapp.states.asset.AssetState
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
            else FlowResult.Error(statusCode = StatusCode.NO_SUCH_ASSET)
        }
    }

    @StartableByRPC
    class ListActivityHistoryByContractId(private val contractId: String, private val filterMap: Map<String, String>): FlowLogic<FlowResult<List<ContractState>>>() {
        @Suspendable
        override fun call(): FlowResult<List<ContractState>> {
            val finderService = serviceHub.cordaService(ContractFinderService::class.java)
            val contractStateList: List<ContractState>? = finderService.findHistoryByContractIdAndFilter(contractId, filterMap)
            return if(contractStateList != null){
                FlowResult.Success(contractStateList)
            }else{
                FlowResult.Success(emptyList())
            }
        }

    }
}
