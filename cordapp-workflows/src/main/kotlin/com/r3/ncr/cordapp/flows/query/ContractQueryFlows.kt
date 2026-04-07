package com.r3.ncr.cordapp.flows.query

import co.paralleluniverse.fibers.Suspendable
import com.r3.ncr.cordapp.flows.FlowResult
import com.r3.ncr.cordapp.flows.StatusCode
import com.r3.ncr.cordapp.services.contract.ContractFinderService
import com.r3.ncr.cordapp.states.contract.ContractState
import net.corda.core.flows.FlowLogic
import net.corda.core.flows.StartableByRPC
import net.corda.core.node.services.Vault
import net.corda.core.node.services.vault.PageSpecification
import net.corda.core.node.services.vault.QueryCriteria

object ContractQueryFlows {
    @StartableByRPC
    class GetContractById(private val contractId: String) : FlowLogic<FlowResult<ContractState?>>() {

        @Suspendable
        override fun call(): FlowResult<ContractState?> {
            val finderService = serviceHub.cordaService(ContractFinderService::class.java)
            val contract: ContractState? = finderService.getContractState(contractId = contractId)
            return if (contract != null) FlowResult.Success(contract)
            else FlowResult.Error(statusCode = StatusCode.NO_SUCH_ASSET)
        }
    }

    @StartableByRPC
    class ListActivityHistoryByContractId(
        private val contractId: String,
        private val filterMap: Map<String, String>,
        private val pageSpecification: PageSpecification
    ) : FlowLogic<FlowResult<Vault.Page<ContractState>>>() {
        @Suspendable
        override fun call(): FlowResult<Vault.Page<ContractState>> {
            val finderService = serviceHub.cordaService(ContractFinderService::class.java)
            return FlowResult.Success(
                finderService.findHistoryByContractIdAndFilter(
                    contractId,
                    filterMap,
                    pageSpecification
                )
            )
        }
    }

    @StartableByRPC
    class ListContractsByFilters(
        private val filterMap: Map<String, String>,
        private val pageSpecification: PageSpecification,
        private val sortCriteria: Pair<String, String>?
    ) : FlowLogic<FlowResult<Vault.Page<ContractState>>>() {
        @Suspendable
        override fun call(): FlowResult<Vault.Page<ContractState>> {
            val finderService = serviceHub.cordaService(ContractFinderService::class.java)
            return FlowResult.Success(
                finderService.findAllByFilter(
                    filterMap,
                    pageSpecification,
                    sortCriteria
                )
            )
        }
    }

    @StartableByRPC
    class GetContractByContractNbrAndModifier(private val contractNbr: String, private val contractModifier: String) :
        FlowLogic<FlowResult<ContractState?>>() {
        @Suspendable
        override fun call(): FlowResult<ContractState?> {
            val finderService = serviceHub.cordaService(ContractFinderService::class.java)
            val contract: ContractState? = finderService.getContractByContractNbrAndModifier(
                contractNbr = contractNbr,
                contractModifier = contractModifier
            )
            return if (contract != null) FlowResult.Success(contract)
            else FlowResult.Error(statusCode = StatusCode.NO_SUCH_ASSET)
        }
    }
}
