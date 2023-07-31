package com.r3.ncr.cordapp.services.asset

import com.r3.ncr.cordapp.flows.toBooleanVal
import com.r3.ncr.cordapp.schema.NcrSchemaV1
import com.r3.ncr.cordapp.states.asset.*
import java.util.UUID
import net.corda.core.node.AppServiceHub
import net.corda.core.node.services.CordaService
import net.corda.core.node.services.Vault
import net.corda.core.node.services.queryBy
import net.corda.core.node.services.vault.Builder.equal
import net.corda.core.node.services.vault.PageSpecification
import net.corda.core.node.services.vault.QueryCriteria
import net.corda.core.node.services.vault.QueryCriteria.VaultCustomQueryCriteria
import net.corda.core.node.services.vault.Sort
import net.corda.core.node.services.vault.SortAttribute
import net.corda.core.serialization.SingletonSerializeAsToken

@CordaService
class AssetFinderService(private val serviceHub: AppServiceHub) : SingletonSerializeAsToken() {

    fun getAssetStateById(assetId: String): AssetState? {
        val inputCriteria = VaultCustomQueryCriteria(
            NcrSchemaV1.PersistentAsset::id.equal(UUID.fromString(assetId))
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

    fun findAssetHistoryByAssetIdAndFilter(
        assetId: String, filterMap: Map<String, String>, pageSpecification: PageSpecification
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
            VaultCustomQueryCriteria(NcrSchemaV1.PersistentAsset::id.equal(UUID.fromString(assetId)), stateStatus)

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

}