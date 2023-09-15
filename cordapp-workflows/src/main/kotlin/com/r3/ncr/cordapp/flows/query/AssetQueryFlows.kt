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
import net.corda.core.messaging.FlowHandle
import net.corda.core.node.services.Vault
import net.corda.core.node.services.vault.PageSpecification
import net.corda.core.utilities.getOrThrow
import java.util.*

object AssetQueryFlows {
    @StartableByRPC
    class GetAssetById(private val assetId: String) : FlowLogic<FlowResult<AssetState?>>() {

        @Suspendable
        override fun call(): FlowResult<AssetState?> {
            val finderService = serviceHub.cordaService(AssetFinderService::class.java)
            val asset: AssetState? = finderService.getAssetStateById(assetId = assetId)
            return if (asset != null) FlowResult.Success(asset)
            else FlowResult.Error(StatusCode.NO_SUCH_ASSET, null)
        }
    }

    @StartableByRPC
    class GetOpenProposalsByAssetId(private val assetId: String) : FlowLogic<FlowResult<List<AssetProposalState>?>>() {
        @Suspendable
        override fun call(): FlowResult<List<AssetProposalState>?> {
            val finderService = serviceHub.cordaService(AssetFinderService::class.java)
            val assetProposalList: List<AssetProposalState> = finderService.getAssetProposalByAssetId(assetId = assetId)
            return FlowResult.Success(assetProposalList)
        }

    }

    @StartableByRPC
    class GetOpenProposalsByAssetIdAndCustomerIdAndAction(
        private val assetId: String,
        private val customerId: String? = null,
        private val action: AssetProposalAction? = null
    ) : FlowLogic<FlowResult<List<AssetProposalState>?>>() {
        @Suspendable
        override fun call(): FlowResult<List<AssetProposalState>?> {
            val finderService = serviceHub.cordaService(AssetFinderService::class.java)
            val assetProposalList: List<AssetProposalState> = finderService.getAssetProposalByAssetIdAndCustomerId(
                assetId = assetId, customerId = customerId, action = action
            )
            return FlowResult.Success(assetProposalList)
        }
    }

    @StartableByRPC
    class GetProposalByProposalId(private val proposalId: String) : FlowLogic<FlowResult<AssetProposalState>>() {
        @Suspendable
        override fun call(): FlowResult<AssetProposalState> {
            val finderService = serviceHub.cordaService(AssetFinderService::class.java)
            val assetProposalState: AssetProposalState? = finderService.getAssetProposalByProposalId(proposalId)
            return if (assetProposalState != null) {
                FlowResult.Success(assetProposalState)
            } else {
                FlowResult.Error(statusCode = StatusCode.NO_SUCH_PROPOSAL, args = *arrayOf(proposalId))
            }
        }

    }

    @StartableByRPC
    class ListActivityHistoryByAsset(
        private val assetId: String,
        private val filterMap: Map<String, String>,
        private val pageSpecification: PageSpecification
    ) : FlowLogic<FlowResult<Vault.Page<AssetState>>>() {
        @Suspendable
        override fun call(): FlowResult<Vault.Page<AssetState>> {
            val finderService = serviceHub.cordaService(AssetFinderService::class.java)
            val assetStateList: Vault.Page<AssetState> =
                finderService.findAssetHistoryByAssetIdAndFilter(assetId, filterMap, pageSpecification)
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
    class ConsolidateServiceByAssetIds(
        private val assetsIds: List<String>
    ) : FlowLogic<FlowResult<List<String>>>() {
        @Suspendable
        override fun call(): FlowResult<List<String>> {
            val finderService = serviceHub.cordaService(AssetFinderService::class.java)
            val services = mutableSetOf<String>()
            var pageNumber = 1
            val pageSize = 100
            do {
                val pageSpec = PageSpecification(pageNumber = pageNumber, pageSize = pageSize)
                val page = finderService.consolidateServicesByAssetIds(assetsIds.map { UUID.fromString(it) }, pageSpec)
                page.states.forEach { stateRef ->
                    services.addAll(stateRef.state.data.services)
                }
                pageNumber++
            } while ((pageSpec.pageSize * (pageNumber - 1)) <= (page.totalStatesAvailable))
            return FlowResult.Success(services.toList())
        }
    }

}
