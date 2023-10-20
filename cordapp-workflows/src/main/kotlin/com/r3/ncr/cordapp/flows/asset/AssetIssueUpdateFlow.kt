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
            logger.info("Running AssetIssueUpdate Flow")
            val ledgerRepository: LedgerRepository = serviceHub.cordaService(LedgerRepository::class.java)

            val existingLedgerAssets = mutableListOf<AssetData>()
            val nonExistingLedgerAssets = mutableListOf<AssetData>()
            assetDataList.forEach { assetData ->
                val assetStateRef = ledgerRepository.findAssetStateAndRefByItemInstanceNbr(assetData.itemInstanceNbr)
                if (assetStateRef != null) {
                    existingLedgerAssets.add(assetData.copy(assetId = assetStateRef.state.data.assetId))
                } else {
                    nonExistingLedgerAssets.add(assetData)
                }
            }

            val assetFlowResponse = mutableListOf<SingleAssetFlowResponse>()
            if (existingLedgerAssets.isNotEmpty()) {
                assetFlowResponse.addAll(subFlow(UpdateAssetFlow.Initiator(existingLedgerAssets)))
            }

            if (nonExistingLedgerAssets.isNotEmpty()) {
                assetFlowResponse.addAll(subFlow(IssueAssetFlow.Initiator(nonExistingLedgerAssets)))
            }

            return FlowResult.Success(assetFlowResponse)
        }

    }

}
