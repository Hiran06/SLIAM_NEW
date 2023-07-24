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

        return serviceHub.vaultService.queryBy<AssetState>(inputCriteria and unConsumedCriteria).states.map { it.state.data }.singleOrNull()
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
        var criteria: QueryCriteria =
            VaultCustomQueryCriteria(NcrSchemaV1.PersistentAsset::id.equal(UUID.fromString(assetId)))

        val customerId = filterMap["customerId"]
        if (!customerId.isNullOrBlank()) {
            criteria = criteria.and(
                VaultCustomQueryCriteria(
                    NcrSchemaV1.PersistentAsset::customerId.equal(customerId)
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

        val serviceProviderId = filterMap["serviceProviderId"]
        if (!serviceProviderId.isNullOrBlank()) {
            criteria = criteria.and(
                VaultCustomQueryCriteria(
                    NcrSchemaV1.PersistentAsset::serviceProviderId.equal(UUID.fromString(serviceProviderId))
                )
            )
        }

        val softwareKeyId = filterMap["softwareKeyId"]
        if (!softwareKeyId.isNullOrBlank()) {
            criteria = criteria.and(
                VaultCustomQueryCriteria(
                    NcrSchemaV1.PersistentAsset::softwareKeyId.equal(UUID.fromString(softwareKeyId))
                )
            )
        }

        val siteId = filterMap["siteId"]
        if (!siteId.isNullOrBlank()) {
            criteria = criteria.and(
                VaultCustomQueryCriteria(
                    NcrSchemaV1.PersistentAsset::siteId.equal(UUID.fromString(siteId))
                )
            )
        }

        val atDestination = filterMap["atDestination"]
        if (!atDestination.isNullOrBlank()) {
            criteria = criteria.and(
                VaultCustomQueryCriteria(
                    NcrSchemaV1.PersistentAsset::atDestination.equal(atDestination!!.toBooleanVal())
                )
            )
        }

        val retired = filterMap["retired"]
        if (!retired.isNullOrBlank()) {
            criteria = criteria.and(
                VaultCustomQueryCriteria(
                    NcrSchemaV1.PersistentAsset::retired.equal(retired!!.toBooleanVal())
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

        val ownerUpdated = filterMap["ownerUpdated"]
        if (!ownerUpdated.isNullOrBlank()) {
            criteria = criteria.and(
                VaultCustomQueryCriteria(
                    NcrSchemaV1.PersistentAsset::ownerUpdated.equal(ownerUpdated!!.toBooleanVal())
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

        val consumedCriteria = QueryCriteria.VaultQueryCriteria(status = Vault.StateStatus.CONSUMED)

        return serviceHub.vaultService.queryBy(
            criteria = criteria and consumedCriteria, paging = pageSpecification, sorting = Sort(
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