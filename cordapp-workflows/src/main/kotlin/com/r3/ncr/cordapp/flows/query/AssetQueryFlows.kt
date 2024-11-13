package com.r3.ncr.cordapp.flows.query

import co.paralleluniverse.fibers.Suspendable
import com.r3.ncr.cordapp.flows.FlowResult
import com.r3.ncr.cordapp.flows.StatusCode
import com.r3.ncr.cordapp.services.asset.AssetFinderService
import com.r3.ncr.cordapp.states.asset.AssetState
import net.corda.core.flows.FlowLogic
import net.corda.core.flows.StartableByRPC
import net.corda.core.node.services.Vault
import net.corda.core.node.services.vault.PageSpecification

object AssetQueryFlows {

    @StartableByRPC
    class GetAssetByItemInstance(private val itemInstanceNbr: String) : FlowLogic<FlowResult<AssetState?>>() {

        @Suspendable
        override fun call(): FlowResult<AssetState?> {
            val finderService = serviceHub.cordaService(AssetFinderService::class.java)
            val asset: AssetState? = finderService.getAssetStateByItemInstanceNbr(itemInstanceNbr = itemInstanceNbr)
            return if (asset != null) FlowResult.Success(asset)
            else FlowResult.Error(StatusCode.NO_SUCH_ASSET, null)
        }
    }

    @StartableByRPC
    class ListActivityHistoryByAsset(
        private val itemInstance: String,
        private val filterMap: Map<String, String>,
        private val pageSpecification: PageSpecification
    ) : FlowLogic<FlowResult<Vault.Page<AssetState>>>() {
        @Suspendable
        override fun call(): FlowResult<Vault.Page<AssetState>> {
            val finderService = serviceHub.cordaService(AssetFinderService::class.java)
            val assetStateList: Vault.Page<AssetState> =
                finderService.findAssetHistoryByAssetItemInstanceAndFilter(itemInstance, filterMap, pageSpecification)
            return FlowResult.Success(assetStateList)
        }
    }

    @StartableByRPC
    class ListAutoMovedAssets(
        private val pageSpecification: PageSpecification
    ) : FlowLogic<FlowResult<Vault.Page<AssetState>>>() {
        @Suspendable
        override fun call(): FlowResult<Vault.Page<AssetState>> {
            val finderService = serviceHub.cordaService(AssetFinderService::class.java)
            return FlowResult.Success(
                finderService.findAllByFilter(
                    mapOf("autoMoved" to "true"),
                    pageSpecification
                )
            )
        }
    }

    @StartableByRPC
    class GetAssetByItemInstanceNbrList(private val itemInstanceNbrList: List<String>) :
        FlowLogic<FlowResult<List<AssetState>>>() {
        @Suspendable
        override fun call(): FlowResult<List<AssetState>> {
            val finderService = serviceHub.cordaService(AssetFinderService::class.java)
            val assets = finderService.findByItemInstances(itemInstanceNbrList)
            return FlowResult.Success(assets)
        }
    }

    @StartableByRPC
    class ListAutoModifiedAssets(
        private val pageSpecification: PageSpecification
    ) : FlowLogic<FlowResult<Vault.Page<AssetState>>>() {
        @Suspendable
        override fun call(): FlowResult<Vault.Page<AssetState>> {
            val finderService = serviceHub.cordaService(AssetFinderService::class.java)
            return FlowResult.Success(
                finderService.listAutoModifiedAssets(
                    pageSpecification
                )
            )
        }
    }

    @StartableByRPC
    class ConsolidateServiceByAssetItemInstances(
        private val itemInstances: List<String>
    ) : FlowLogic<FlowResult<List<String>>>() {
        @Suspendable
        override fun call(): FlowResult<List<String>> {
            val finderService = serviceHub.cordaService(AssetFinderService::class.java)
            val services = mutableSetOf<String>()
            var pageNumber = 1
            val pageSize = 100
            do {
                val pageSpec = PageSpecification(pageNumber = pageNumber, pageSize = pageSize)
                val page = finderService.consolidateServicesByAssetItemInstances(itemInstances.map { it }, pageSpec)
                page.states.forEach { stateRef ->
                    services.addAll(stateRef.state.data.services)
                }
                pageNumber++
            } while ((pageSpec.pageSize * (pageNumber - 1)) <= (page.totalStatesAvailable))
            return FlowResult.Success(services.toList())
        }
    }

}
