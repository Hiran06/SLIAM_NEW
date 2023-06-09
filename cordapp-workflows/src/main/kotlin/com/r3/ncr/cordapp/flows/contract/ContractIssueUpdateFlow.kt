package com.r3.ncr.cordapp.flows.contract

import co.paralleluniverse.fibers.Suspendable
import com.r3.ncr.cordapp.flows.FlowResult
import com.r3.ncr.cordapp.services.LedgerRepository
import com.r3.ncr.cordapp.states.contract.ContractData
import com.r3.ncr.cordapp.states.contract.ContractIdentifier
import com.r3.ncr.cordapp.states.contract.ContractState
import net.corda.core.contracts.StateAndRef
import net.corda.core.flows.*
import net.corda.core.utilities.ProgressTracker

object ContractIssueUpdateFlow {
    @InitiatingFlow
    @StartableByRPC
    class Initiator(private val contractData: ContractData) : FlowLogic<FlowResult<ContractIdentifier>>() {
        override val progressTracker = ProgressTracker()

        @Suspendable
        override fun call(): FlowResult<ContractIdentifier> {
            logger.info("Running AutomatedContractIssueUpdate Flow")
            val ledgerRepository: LedgerRepository = serviceHub.cordaService(LedgerRepository::class.java)

            val contractStateRef : StateAndRef<ContractState>? = ledgerRepository.findContractStateAndRefByContractNbrAndModifier(contractData.contractNbr, contractData.contractModifier)
            val flowResult :FlowResult<ContractIdentifier> = if(contractStateRef != null){
                subFlow(UpdateContractFlow.Initiator(contractStateRef.state.data.contractId.toString(), contractData))
            }else{
                subFlow(IssueContractFlow.Initiator(contractData))
            }
            return flowResult
        }

    }

}
