package com.r3.ncr.cordapp.flows.contract

import co.paralleluniverse.fibers.Suspendable
import com.r3.ncr.cordapp.flows.FlowResult
import com.r3.ncr.cordapp.flows.contract.subflow.AutomatedContractIssueFlow
import com.r3.ncr.cordapp.flows.contract.subflow.AutomatedContractUpdateFlow
import com.r3.ncr.cordapp.services.LedgerRepository
import com.r3.ncr.cordapp.states.contract.ContractData
import com.r3.ncr.cordapp.states.contract.ContractState
import net.corda.core.contracts.StateAndRef
import net.corda.core.flows.*
import net.corda.core.utilities.ProgressTracker
import java.util.*

object AutomatedContractIssueUpdateFlow {
    @InitiatingFlow
    @StartableByRPC
    class Initiator(private val contractData: ContractData) : FlowLogic<FlowResult<UUID>>() {
        override val progressTracker = ProgressTracker()

        @Suspendable
        override fun call(): FlowResult<UUID> {
            logger.info("Running AutomatedContractIssueUpdate Flow")
            val ledgerRepository: LedgerRepository = serviceHub.cordaService(LedgerRepository::class.java)

            val contractStateRef : StateAndRef<ContractState>? = ledgerRepository.findContractStateAndRefByContractNbr(contractData.contractNbr)
            val flowResult :FlowResult<UUID> = if(contractStateRef != null){
                subFlow(AutomatedContractUpdateFlow.Initiator(contractStateRef.state.data.linearId.id.toString(), contractData))
            }else{
                subFlow(AutomatedContractIssueFlow.Initiator(contractData))
            }
            return flowResult
        }

    }

}
