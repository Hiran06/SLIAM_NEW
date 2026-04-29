package com.r3.ncr.cordapp.flows.asset

import co.paralleluniverse.fibers.Suspendable
import com.r3.ncr.cordapp.flows.FlowResult
import com.r3.ncr.cordapp.services.LedgerRepository
import com.r3.ncr.cordapp.states.asset.AssetData
import com.r3.ncr.cordapp.states.asset.AssetState
import com.r3.ncr.cordapp.states.asset.SingleAssetFlowResponse
import net.corda.core.contracts.StateAndRef
import net.corda.core.flows.FlowLogic
import net.corda.core.flows.InitiatingFlow
import net.corda.core.flows.StartableByRPC
import net.corda.core.utilities.ProgressTracker

/**
 * This Flow to be called on Bulk ingestion of Asset for issuance, update or retirement
 * */
object AssetIssueUpdateFlow {
    @InitiatingFlow
    @StartableByRPC
    class Initiator(private val assetDataList: List<AssetData>) :
        FlowLogic<FlowResult<List<SingleAssetFlowResponse>>>() {
        override val progressTracker = ProgressTracker()

        @Suspendable
        override fun call(): FlowResult<List<SingleAssetFlowResponse>> {
            logger.debug("Start AssetIssueUpdate Flow")
            val ledgerRepository: LedgerRepository = serviceHub.cordaService(LedgerRepository::class.java)
            val existingLedgerAssets = mutableListOf<Pair<AssetData, StateAndRef<AssetState>>>()
            val nonExistingLedgerAssets = mutableListOf<AssetData>()
            val assetFlowResponse = mutableListOf<SingleAssetFlowResponse>()

            val itemInstanceNbrs = assetDataList.map { it.itemInstanceNbr }
            val existingStatesMap =
                ledgerRepository.findAssetStatesByItemInstanceNbrs(itemInstanceNbrs)
            logger.debug("existingStatesMap size =>${existingStatesMap.size}")
            assetDataList.forEach { assetData ->
                val stateAndRef = existingStatesMap[assetData.itemInstanceNbr]
                if (stateAndRef != null) {
                    val enrichedAssetData =
                        assetData.copy(assetId = stateAndRef.state.data.assetId)
                    existingLedgerAssets.add(enrichedAssetData to stateAndRef)
                } else {
                    nonExistingLedgerAssets.add(assetData)
                }
            }

            if (existingLedgerAssets.isNotEmpty()) {
                val response = subFlow(UpdateAssetFlow.Initiator(existingLedgerAssets))
                assetFlowResponse.addAll(response)
            }
            if (nonExistingLedgerAssets.isNotEmpty()) {
                var response: List<SingleAssetFlowResponse>? =
                    subFlow(IssueAssetFlow.Initiator(nonExistingLedgerAssets))
                if (response != null) {
                    assetFlowResponse.addAll(response)
                }
            }
            return FlowResult.Success(assetFlowResponse)
        }
    }
}