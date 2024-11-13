package com.r3.ncr.cordapp.flows.asset

import co.paralleluniverse.fibers.Suspendable
import com.r3.ncr.cordapp.flows.FlowResult
import com.r3.ncr.cordapp.services.LedgerRepository
import com.r3.ncr.cordapp.states.asset.AssetData
import com.r3.ncr.cordapp.states.asset.SingleAssetFlowResponse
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
           /* val assetIssueService: AssetIssueUpdateService =
                serviceHub.cordaService(AssetIssueUpdateService::class.java)*/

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
                // var response:  List<SingleAssetFlowResponse>? =   assetIssueService.updateAssets(existingLedgerAssets)
                var response: List<SingleAssetFlowResponse>? = subFlow(UpdateAssetFlow.Initiator(existingLedgerAssets))
                if (response != null) {
                    assetFlowResponse.addAll(response)
                }
            }
            if (nonExistingLedgerAssets.isNotEmpty()) {
                //var response:  List<SingleAssetFlowResponse>? =   assetIssueService.issueAssets(nonExistingLedgerAssets)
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
