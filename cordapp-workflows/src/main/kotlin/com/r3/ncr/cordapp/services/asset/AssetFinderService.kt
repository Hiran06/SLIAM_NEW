package com.r3.ncr.cordapp.services.asset

import com.r3.ncr.cordapp.flows.toBooleanVal
import com.r3.ncr.cordapp.schema.NcrSchemaV1
import com.r3.ncr.cordapp.states.asset.AssetProposalAction
import com.r3.ncr.cordapp.states.asset.AssetProposalState
import com.r3.ncr.cordapp.states.asset.AssetProposalStatus
import com.r3.ncr.cordapp.states.asset.AssetState
import com.r3.ncr.cordapp.states.asset.AssetStatus
import net.corda.core.node.AppServiceHub
import net.corda.core.node.services.CordaService
import net.corda.core.node.services.Vault
import net.corda.core.node.services.queryBy
import net.corda.core.node.services.vault.Builder.equal
import net.corda.core.node.services.vault.Builder.`in`
import net.corda.core.node.services.vault.PageSpecification
import net.corda.core.node.services.vault.QueryCriteria
import net.corda.core.node.services.vault.QueryCriteria.VaultCustomQueryCriteria
import net.corda.core.node.services.vault.Sort
import net.corda.core.node.services.vault.SortAttribute
import net.corda.core.serialization.SingletonSerializeAsToken
import java.util.*


@CordaService
class AssetFinderService(private val serviceHub: AppServiceHub) : SingletonSerializeAsToken() {

    fun getAssetStateByItemInstanceNbr(itemInstanceNbr: String): AssetState? {
        val inputCriteria = VaultCustomQueryCriteria(
            NcrSchemaV1.PersistentAsset::itemInstanceNbr.equal(itemInstanceNbr)
        )

        val unConsumedCriteria = QueryCriteria.VaultQueryCriteria(status = Vault.StateStatus.UNCONSUMED)

        return serviceHub.vaultService.queryBy<AssetState>(inputCriteria and unConsumedCriteria).states.map { it.state.data }
            .singleOrNull()
    }

    fun getAssetProposalByAssetId(assetId: String): List<AssetProposalState> {
        val inputCriteria = VaultCustomQueryCriteria(
            NcrSchemaV1.PersistentAssetProposal::assetId.equal(UUID.fromString(assetId))
        ).and(
            VaultCustomQueryCriteria(
                NcrSchemaV1.PersistentAssetProposal::status.equal(AssetProposalStatus.Proposed)
            )
        )

        return serviceHub.vaultService.queryBy<AssetProposalState>(inputCriteria).states.map { it.state.data }
    }

    fun getAssetProposalByAssetIdAndCustomerId(
        assetId: String, customerId: String?, action: AssetProposalAction?
    ): List<AssetProposalState> {
        var inputCriteria = VaultCustomQueryCriteria(
            NcrSchemaV1.PersistentAssetProposal::assetId.equal(UUID.fromString(assetId))
        ).and(
            VaultCustomQueryCriteria(
                NcrSchemaV1.PersistentAssetProposal::status.equal(AssetProposalStatus.Proposed)
            )
        )

        if (customerId != null) {
            inputCriteria = inputCriteria.and(
                VaultCustomQueryCriteria(
                    NcrSchemaV1.PersistentAssetProposal::customerId.equal(customerId)
                )
            )
        }

        if (action != null) {
            inputCriteria = inputCriteria.and(
                VaultCustomQueryCriteria(
                    NcrSchemaV1.PersistentAssetProposal::action.equal(action)
                )
            )
        }

        return serviceHub.vaultService.queryBy<AssetProposalState>(inputCriteria).states.map { it.state.data }
    }

    fun getAssetProposalByProposalId(proposalId: String): AssetProposalState? {
        val inputCriteria = VaultCustomQueryCriteria(
            NcrSchemaV1.PersistentAssetProposal::id.equal(UUID.fromString(proposalId))
        )
        return serviceHub.vaultService.queryBy<AssetProposalState>(criteria = inputCriteria).states.map { it.state.data }
            .singleOrNull()
    }

    fun findAssetHistoryByAssetItemInstanceAndFilter(
        itemInstance: String, filterMap: Map<String, String>, pageSpecification: PageSpecification
    ): Vault.Page<AssetState> {
        val includedStatus = filterMap["include"]
        val stateStatus = if (!includedStatus.isNullOrBlank()) {
            when (includedStatus) {
                "all" -> Vault.StateStatus.ALL
                "consumed" -> Vault.StateStatus.CONSUMED
                else -> Vault.StateStatus.UNCONSUMED
            }
        } else {
            Vault.StateStatus.UNCONSUMED
        }

        var customQueryCriteria: QueryCriteria =
            VaultCustomQueryCriteria(NcrSchemaV1.PersistentAsset::itemInstanceNbr.equal(itemInstance), stateStatus)

        val customerId = filterMap["customerId"]
        if (!customerId.isNullOrBlank()) {
            customQueryCriteria = customQueryCriteria.and(
                VaultCustomQueryCriteria(
                    NcrSchemaV1.PersistentAsset::customerId.equal(customerId), stateStatus
                )
            )
        }

        val status = filterMap["status"]
        if (!status.isNullOrBlank()) {
            customQueryCriteria = customQueryCriteria.and(
                VaultCustomQueryCriteria(
                    NcrSchemaV1.PersistentAsset::status.equal(AssetStatus.valueOf(status!!)), stateStatus
                )
            )
        }

        val softwareKeyId = filterMap["softwareKeyId"]
        if (!softwareKeyId.isNullOrBlank()) {
            customQueryCriteria = customQueryCriteria.and(
                VaultCustomQueryCriteria(
                    NcrSchemaV1.PersistentAsset::softwareKeyId.equal(UUID.fromString(softwareKeyId)), stateStatus
                )
            )
        }

        val siteId = filterMap["siteId"]
        if (!siteId.isNullOrBlank()) {
            customQueryCriteria = customQueryCriteria.and(
                VaultCustomQueryCriteria(
                    NcrSchemaV1.PersistentAsset::siteId.equal(UUID.fromString(siteId)), stateStatus
                )
            )
        }

        val atDestination = filterMap["atDestination"]
        if (!atDestination.isNullOrBlank()) {
            customQueryCriteria = customQueryCriteria.and(
                VaultCustomQueryCriteria(
                    NcrSchemaV1.PersistentAsset::atDestination.equal(atDestination!!.toBooleanVal()), stateStatus
                )
            )
        }

        val retired = filterMap["retired"]
        if (!retired.isNullOrBlank()) {
            customQueryCriteria = customQueryCriteria.and(
                VaultCustomQueryCriteria(
                    NcrSchemaV1.PersistentAsset::retired.equal(retired!!.toBooleanVal()), stateStatus
                )
            )
        }

        val contractUpdated = filterMap["contractUpdated"]
        if (!contractUpdated.isNullOrBlank()) {
            customQueryCriteria = customQueryCriteria.and(
                VaultCustomQueryCriteria(
                    NcrSchemaV1.PersistentAsset::contractUpdated.equal(contractUpdated!!.toBooleanVal()), stateStatus
                )
            )
        }

        val serviceUpdated = filterMap["serviceUpdated"]
        if (!serviceUpdated.isNullOrBlank()) {
            customQueryCriteria = customQueryCriteria.and(
                VaultCustomQueryCriteria(
                    NcrSchemaV1.PersistentAsset::serviceUpdated.equal(serviceUpdated!!.toBooleanVal()), stateStatus
                )
            )
        }

        val ownerUpdated = filterMap["ownerUpdated"]
        if (!ownerUpdated.isNullOrBlank()) {
            customQueryCriteria = customQueryCriteria.and(
                VaultCustomQueryCriteria(
                    NcrSchemaV1.PersistentAsset::ownerUpdated.equal(ownerUpdated!!.toBooleanVal()), stateStatus
                )
            )
        }

        val locationUpdated = filterMap["locationUpdated"]
        if (!locationUpdated.isNullOrBlank()) {
            customQueryCriteria = customQueryCriteria.and(
                VaultCustomQueryCriteria(
                    NcrSchemaV1.PersistentAsset::locationUpdated.equal(locationUpdated!!.toBooleanVal()), stateStatus
                )
            )
        }

        return serviceHub.vaultService.queryBy(
            criteria = QueryCriteria.VaultQueryCriteria(status = Vault.StateStatus.ALL).and(customQueryCriteria),
            paging = pageSpecification,
            sorting = Sort(
                listOf(
                    Sort.SortColumn(
                        sortAttribute = SortAttribute.Standard(Sort.VaultStateAttribute.RECORDED_TIME),
                        direction = Sort.Direction.DESC
                    )
                )
            )
        )
    }

    fun findAllByFilter(
        filterMap: Map<String, String>, pageSpecification: PageSpecification
    ): Vault.Page<AssetState> {
        var criteria: QueryCriteria = QueryCriteria.VaultQueryCriteria()

        val itemInstanceNbr = filterMap["itemInstanceNbr"]
        if (!itemInstanceNbr.isNullOrBlank()) {
            criteria = criteria.and(
                VaultCustomQueryCriteria(
                    NcrSchemaV1.PersistentAsset::itemInstanceNbr.equal(itemInstanceNbr)
                )
            )
        }

        val customerNbr = filterMap["customerNbr"]
        if (!customerNbr.isNullOrBlank()) {
            criteria = criteria.and(
                VaultCustomQueryCriteria(
                    NcrSchemaV1.PersistentAsset::customerId.equal(customerNbr)
                )
            )
        }

        val status = filterMap["status"]
        if (!status.isNullOrBlank()) {
            criteria = criteria.and(
                VaultCustomQueryCriteria(
                    NcrSchemaV1.PersistentAsset::status.equal(AssetStatus.valueOf(status!!))
                )
            )
        }

        val ownerUpdated = filterMap["ownerUpdated"]
        if (!ownerUpdated.isNullOrBlank()) {
            criteria = criteria.and(
                VaultCustomQueryCriteria(
                    NcrSchemaV1.PersistentAsset::ownerUpdated.equal(ownerUpdated!!.toBooleanVal())
                )
            )
        }

        val contractUpdated = filterMap["contractUpdated"]
        if (!contractUpdated.isNullOrBlank()) {
            criteria = criteria.and(
                VaultCustomQueryCriteria(
                    NcrSchemaV1.PersistentAsset::contractUpdated.equal(contractUpdated!!.toBooleanVal())
                )
            )
        }

        val serviceUpdated = filterMap["serviceUpdated"]
        if (!serviceUpdated.isNullOrBlank()) {
            criteria = criteria.and(
                VaultCustomQueryCriteria(
                    NcrSchemaV1.PersistentAsset::serviceUpdated.equal(serviceUpdated!!.toBooleanVal())
                )
            )
        }

        val locationUpdated = filterMap["locationUpdated"]
        if (!locationUpdated.isNullOrBlank()) {
            criteria = criteria.and(
                VaultCustomQueryCriteria(
                    NcrSchemaV1.PersistentAsset::locationUpdated.equal(locationUpdated!!.toBooleanVal())
                )
            )
        }

        val autoMoved = filterMap["autoMoved"]
        if (!autoMoved.isNullOrBlank()) {
            criteria = criteria.and(
                VaultCustomQueryCriteria(
                    NcrSchemaV1.PersistentAsset::autoMoved.equal(autoMoved!!.toBooleanVal())
                )
            )
        }

        val autoUpdated = filterMap["autoUpdated"]
        if (!autoUpdated.isNullOrBlank()) {
            criteria = criteria.and(
                VaultCustomQueryCriteria(
                    NcrSchemaV1.PersistentAsset::autoUpdated.equal(autoUpdated!!.toBooleanVal())
                )
            )
        }

        return serviceHub.vaultService.queryBy(
            criteria = criteria, paging = pageSpecification
        )
    }

    fun findByItemInstances(itemInstanceNbrList: List<String>): List<AssetState> {
        var pageNumber = 1
        val pageSize = 100
        val states = mutableListOf<AssetState>()
        do {
            val pageSpec = PageSpecification(pageNumber = pageNumber, pageSize = pageSize)

            val criteria = VaultCustomQueryCriteria(
                NcrSchemaV1.PersistentAsset::itemInstanceNbr.`in`(itemInstanceNbrList)
            )
            val results = serviceHub.vaultService.queryBy<AssetState>(criteria = criteria, paging = pageSpec)
            states.addAll(results.states.map { it.state.data })
            pageNumber++
        } while ((pageSpec.pageSize * (pageNumber - 1)) <= (results.totalStatesAvailable))
        return states
    }


    fun listAutoModifiedAssets(pageSpecification: PageSpecification): Vault.Page<AssetState> {

        val serviceUpdatedCriteria = VaultCustomQueryCriteria(
            NcrSchemaV1.PersistentAsset::serviceUpdated.equal(true)
        )

        val autoMovedCriteria = VaultCustomQueryCriteria(
            NcrSchemaV1.PersistentAsset::autoMoved.equal(true)
        )

        return serviceHub.vaultService.queryBy(
            criteria = serviceUpdatedCriteria or autoMovedCriteria, paging = pageSpecification
        )
    }

    fun consolidateServicesByAssetItemInstances(
        itemInstances: List<String>, pageSpecification: PageSpecification
    ): Vault.Page<AssetState> {

        return serviceHub.vaultService.queryBy(
            criteria = VaultCustomQueryCriteria(
                NcrSchemaV1.PersistentAsset::itemInstanceNbr.`in`(itemInstances)
            ), paging = pageSpecification
        )
    }

}