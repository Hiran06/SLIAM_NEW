package com.r3.ncr.cordapp.flows.contract

import co.paralleluniverse.fibers.Suspendable
import com.r3.ncr.cordapp.flows.FlowResult
import com.r3.ncr.cordapp.services.LedgerRepository
import com.r3.ncr.cordapp.states.contract.ContractData
import com.r3.ncr.cordapp.states.contract.ContractIdentifier
import com.r3.ncr.cordapp.states.contract.ContractState
import net.corda.core.contracts.StateAndRef
import net.corda.core.flows.FlowLogic
import net.corda.core.flows.InitiatingFlow
import net.corda.core.flows.StartableByRPC
import net.corda.core.utilities.ProgressTracker


object ContractIssueUpdateFlow {
    @InitiatingFlow
    @StartableByRPC
    class Initiator(private val contractDataList: List<ContractData>) :
        FlowLogic<List<FlowResult<ContractIdentifier>>>() {
        override val progressTracker = ProgressTracker()

        @Suspendable
        override fun call(): List<FlowResult<ContractIdentifier>> {
            logger.debug("Start AutomatedContractIssueUpdate Flow")
            val ledgerRepository: LedgerRepository = serviceHub.cordaService(LedgerRepository::class.java)
            //val existingContracts = mutableListOf<ContractData>()
            val existingContracts =
                mutableListOf<Pair<ContractData, StateAndRef<ContractState>>>()
            val nonExistingContracts = mutableListOf<ContractData>()
            contractDataList.forEach {
                val contractStateRef: StateAndRef<ContractState>? =
                    ledgerRepository.findContractStateAndRefByContractNbrAndModifier(
                        it.contractNbr,
                        it.contractModifier
                    )
                if (contractStateRef != null) {
                    val enrichedContractData =
                        it.copy(
                            contractId = contractStateRef.state.data.contractId.toString()
                        )
                    existingContracts.add(enrichedContractData to contractStateRef)
                } else {
                    nonExistingContracts.add(it)
                }
            }

            val response = mutableListOf<FlowResult<ContractIdentifier>>()
            if (existingContracts.isNotEmpty()) {
                response.addAll(subFlow(UpdateContractFlow.Initiator(existingContracts)))
            }

            if (nonExistingContracts.isNotEmpty()) {
                response.addAll(subFlow(IssueContractFlow.Initiator(nonExistingContracts)))
            }

            return response
        }
    }
}