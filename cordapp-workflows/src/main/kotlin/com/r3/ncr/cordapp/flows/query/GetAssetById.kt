package com.r3.ncr.cordapp.flows.query

import co.paralleluniverse.fibers.Suspendable
import com.r3.ncr.cordapp.flows.FlowResult
import com.r3.ncr.cordapp.flows.StatusCode
import com.r3.ncr.cordapp.services.asset.AssetFinderService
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
    class GetOpenProposalByAssetId(private val assetId: String): FlowLogic<FlowResult<List<AssetProposalState>?>>() {
        @Suspendable
        override fun call(): FlowResult<List<AssetProposalState>?> {
            val finderService = serviceHub.cordaService(AssetFinderService::class.java)
            val assetProposalList: List<AssetProposalState> = finderService.getAssetProposalByAssetId(assetId = assetId)
            return FlowResult.Success(assetProposalList)
        }

    }

}
