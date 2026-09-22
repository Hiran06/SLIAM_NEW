package com.r3.ncr.cordapp.flows.service

import co.paralleluniverse.fibers.Suspendable
import com.r3.ncr.cordapp.flows.FlowResult
import com.r3.ncr.cordapp.services.LedgerRepository
import com.r3.ncr.cordapp.states.service.EntitlementWrapper
import com.r3.ncr.cordapp.states.service.ServiceData
import com.r3.ncr.cordapp.states.service.ServiceIdentifier
import com.r3.ncr.cordapp.states.service.ServiceState
import com.r3.ncr.cordapp.states.service.SuggestedAction
import net.corda.core.contracts.StateAndRef
import net.corda.core.flows.FlowLogic
import net.corda.core.flows.InitiatingFlow
import net.corda.core.flows.StartableByRPC
import net.corda.core.utilities.ProgressTracker

object ServicesAutomationUpdateFlow {
	@InitiatingFlow
	@StartableByRPC
	class Initiator(private val entitlementWrappers: List<EntitlementWrapper>) :
		FlowLogic<FlowResult<List<ServiceIdentifier>>>() {

		override val progressTracker = ProgressTracker()

		companion object {
			private const val BATCH_SIZE = 50
		}

		@Suspendable
		override fun call(): FlowResult<List<ServiceIdentifier>> {
			logger.info("Start ServicesAutomationUpdateFlow with ${entitlementWrappers.size} entitlement wrappers")
			val ledgerRepository: LedgerRepository = serviceHub.cordaService(LedgerRepository::class.java)
			val serviceFlowResponse = mutableListOf<ServiceIdentifier>()

			// Batch accumulators
			var updateInputsBatch = mutableListOf<Pair<ServiceData?, StateAndRef<ServiceState>>>()
			var issueInputsBatch = mutableListOf<ServiceData>()
			var currentBatchCount = 0

            entitlementWrappers.forEach { it ->
                val serialNbr = it.serialNbr
                val serialServices = it.addedServices + it.removedServices
				logger.info("Processing services for serial $serialNbr, count=${serialServices.size}")

				val updateInputs = mutableMapOf<String, Pair<ServiceData?, StateAndRef<ServiceState>>>()
				val issueInputs = mutableListOf<ServiceData>()

				val existingStateRefs = ledgerRepository.findServiceStatesBySerialNbr(serialNbr)
                existingStateRefs.forEach { stateRef ->
                    val state = stateRef.state.data
                    if(state.isSuggested){
                        serialServices.find {
                            it.contractIdentifier == state.contractIdentifier &&
                            it.subLineNbr == state.subLineNbr &&
                            it.serviceNbr == state.serviceNbr
                        }.let { serviceData ->
                            if(serviceData == null && state.suggestedAction == SuggestedAction.ADD) {
                                updateInputs[state.contractIdentifier + "_" + state.subLineNbr + "_" + state.serviceNbr] =
                                    null to stateRef
                            }
                        }
                    }
                }

                val existingStateRefsMap = existingStateRefs.associateBy {
                    it.state.data.contractIdentifier + "_" + it.state.data.subLineNbr + "_" + it.state.data.serviceNbr
                }
				serialServices.forEach { serviceData ->
					val stateAndRef = existingStateRefsMap[serviceData.contractIdentifier + "_" + serviceData.subLineNbr + "_" + serviceData.serviceNbr]
					if (stateAndRef != null) {
                        updateInputs[serviceData.contractIdentifier + "_" + serviceData.subLineNbr + "_" + serviceData.serviceNbr] = serviceData to stateAndRef
					} else {
                        issueInputs.add(serviceData)
					}
				}

				// Add to batch accumulators
				updateInputsBatch.addAll(updateInputs.values)
				issueInputsBatch.addAll(issueInputs)
				currentBatchCount++

				// Execute subflows when batch size is reached
				if (currentBatchCount >= BATCH_SIZE) {
					logger.info("Batch size reached ($currentBatchCount assets). Executing subflows with ${updateInputsBatch.size} updates and ${issueInputsBatch.size} issues")
					
					if (updateInputsBatch.isNotEmpty()) {
						val uResponse = subFlow(UpdateServiceFlow.Initiator(updateInputsBatch))
						serviceFlowResponse.addAll(uResponse.mapNotNull { it.result })
					}

					if (issueInputsBatch.isNotEmpty()) {
						val iResponse = subFlow(IssueServiceFlow.Initiator(issueInputsBatch))
						serviceFlowResponse.addAll(iResponse.mapNotNull { it.result })
					}

					// Reset batch accumulators
					updateInputsBatch = mutableListOf()
					issueInputsBatch = mutableListOf()
					currentBatchCount = 0
				}
			}

			// Process remaining items in the final batch
			if (currentBatchCount > 0) {
				logger.info("Processing final batch of $currentBatchCount assets with ${updateInputsBatch.size} updates and ${issueInputsBatch.size} issues")
				
				if (updateInputsBatch.isNotEmpty()) {
					val uResponse = subFlow(UpdateServiceFlow.Initiator(updateInputsBatch))
					serviceFlowResponse.addAll(uResponse.mapNotNull { it.result })
				}

				if (issueInputsBatch.isNotEmpty()) {
					val iResponse = subFlow(IssueServiceFlow.Initiator(issueInputsBatch))
					serviceFlowResponse.addAll(iResponse.mapNotNull { it.result })
				}
			}

			return FlowResult.Success(serviceFlowResponse)
		}
	}
}