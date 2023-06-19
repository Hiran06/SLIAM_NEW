package com.r3.ncr.cordapp.flows.query

import co.paralleluniverse.fibers.Suspendable
import com.r3.ncr.cordapp.flows.FlowResult
import com.r3.ncr.cordapp.flows.StatusCode
import com.r3.ncr.cordapp.services.asset.AssetFinderService
import com.r3.ncr.cordapp.states.asset.AssetProposalAction
import com.r3.ncr.cordapp.states.asset.AssetProposalState
import com.r3.ncr.cordapp.states.asset.AssetState
import net.corda.core.flows.FlowLogic
import net.corda.core.flows.StartableByRPC

object AssetQueryFlows{
    @StartableByRPC
    class GetAssetById(private val assetId: String): FlowLogic<FlowResult<AssetState?>>() {

        @Suspendable
        override fun call(): FlowResult<AssetState?> {
            val finderService = serviceHub.cordaService(AssetFinderService::class.java)
            val asset: AssetState? = finderService.getAssetStateById(assetId = assetId)
            return if(asset != null) FlowResult.Success(asset)
            else FlowResult.Error(StatusCode.NO_SUCH_ASSET, null)
        }
    }

    @StartableByRPC
    class GetAssetHistory(private val assetId: String): FlowLogic<FlowResult<AssetState?>>() {

        @Suspendable
        override fun call(): FlowResult<AssetState?> {
            val finderService = serviceHub.cordaService(AssetFinderService::class.java)
            val asset: AssetState? = finderService.getAssetStateById(assetId = assetId)
            return if(asset != null) FlowResult.Success(asset)
            else FlowResult.Error(StatusCode.NO_SUCH_ASSET, null)
        }

    }

    @StartableByRPC
    class GetOpenProposalsByAssetId(private val assetId: String): FlowLogic<FlowResult<List<AssetProposalState>?>>() {
        @Suspendable
        override fun call(): FlowResult<List<AssetProposalState>?> {
            val finderService = serviceHub.cordaService(AssetFinderService::class.java)
            val assetProposalList: List<AssetProposalState> = finderService.getAssetProposalByAssetId(assetId = assetId)
            return FlowResult.Success(assetProposalList)
        }

    }

    @StartableByRPC
    class GetOpenProposalsByAssetIdAndCustomerIdAndAction(private val assetId: String, private val customerId: String, private val action: AssetProposalAction?): FlowLogic<FlowResult<List<AssetProposalState>?>>() {
        @Suspendable
        override fun call(): FlowResult<List<AssetProposalState>?> {
            val finderService = serviceHub.cordaService(AssetFinderService::class.java)
            val assetProposalList: List<AssetProposalState> = finderService.getAssetProposalByAssetIdAndCustomerId(assetId = assetId, customerId= customerId, action = action)
            return FlowResult.Success(assetProposalList)
        }
    }

    @StartableByRPC
    class GetProposalByProposalId(private val proposalId: String): FlowLogic<FlowResult<AssetProposalState>>() {
        @Suspendable
        override fun call(): FlowResult<AssetProposalState> {
            val finderService = serviceHub.cordaService(AssetFinderService::class.java)
            val assetProposalState: AssetProposalState? = finderService.getAssetProposalByProposalId(proposalId)
            return if(assetProposalState != null){
                FlowResult.Success(assetProposalState)
            }else{
                FlowResult.Error(statusCode = StatusCode.NO_SUCH_PROPOSAL, args = *arrayOf(proposalId))
            }
        }

    }

    @StartableByRPC
    class ListActivityHistoryByAsset(private val assetId: String, private val filterMap: Map<String, String>): FlowLogic<FlowResult<List<AssetState>>>() {
        @Suspendable
        override fun call(): FlowResult<List<AssetState>> {
            val finderService = serviceHub.cordaService(AssetFinderService::class.java)
            val assetStateList: List<AssetState>? = finderService.findAssetHistoryByAssetIdAndFilter(assetId, filterMap)
            return if(assetStateList != null){
                FlowResult.Success(assetStateList)
            }else{
                FlowResult.Success(emptyList())
            }
        }

    }

}
