package com.r3.ncr.cordapp.flows.service

import co.paralleluniverse.fibers.Suspendable
import com.r3.ncr.cordapp.flows.FlowResult
import com.r3.ncr.cordapp.services.LedgerRepository
import com.r3.ncr.cordapp.states.service.ServiceData
import com.r3.ncr.cordapp.states.service.ServiceIdentifier
import com.r3.ncr.cordapp.states.service.ServiceState
import net.corda.core.contracts.StateAndRef
import net.corda.core.flows.FlowLogic
import net.corda.core.flows.InitiatingFlow
import net.corda.core.flows.StartableByRPC
import net.corda.core.utilities.ProgressTracker

object ServiceIssueUpdateFlow {
    @InitiatingFlow
    @StartableByRPC
    class Initiator(private val serviceDataList: List<ServiceData>) :
        FlowLogic<FlowResult<List<ServiceIdentifier>>>() {
        override val progressTracker = ProgressTracker()

        companion object {
            private const val BATCH_SIZE = 100
        }

        @Suspendable
        override fun call(): FlowResult<List<ServiceIdentifier>> {
            logger.debug("Start ServiceIssueUpdate Flow")
            val ledgerRepository: LedgerRepository = serviceHub.cordaService(LedgerRepository::class.java)
            val serviceFlowResponse = mutableListOf<ServiceIdentifier>()

            serviceDataList.chunked(BATCH_SIZE).forEach { batch ->
                val subLineNbrs = batch.mapNotNull { it.subLineNbr }
                val existingStatesMap = ledgerRepository.findServiceStatesBySubLineNbrs(subLineNbrs)
                    .associateBy { it.state.data.contractIdentifier + "_" + it.state.data.subLineNbr }
                logger.debug("existingStatesMap size => ${existingStatesMap.size}")

                val existingServices = mutableListOf<Pair<ServiceData, StateAndRef<ServiceState>>>()
                val nonExistingServices = mutableListOf<ServiceData>()

                batch.forEach { serviceData ->
                    val stateAndRef = existingStatesMap[serviceData.contractIdentifier + "_" + serviceData.subLineNbr]
                    if (stateAndRef != null) {
                        existingServices.add(serviceData to stateAndRef)
                    } else {
                        nonExistingServices.add(serviceData)
                    }
                }

                if (existingServices.isNotEmpty()) {
                    val response = subFlow(UpdateServiceFlow.Initiator(existingServices))
                    serviceFlowResponse.addAll(response.mapNotNull { it.result })
                }

                if (nonExistingServices.isNotEmpty()) {
                    val response = subFlow(IssueServiceFlow.Initiator(nonExistingServices))
                    serviceFlowResponse.addAll(response.mapNotNull { it.result })
                }
            }

            return FlowResult.Success(serviceFlowResponse)
        }
    }
}