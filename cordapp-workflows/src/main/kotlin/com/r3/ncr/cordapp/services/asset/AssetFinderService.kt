package com.r3.ncr.cordapp.services.asset

import com.r3.ncr.cordapp.schema.NcrSchemaV1
import com.r3.ncr.cordapp.states.asset.AssetProposalState
import com.r3.ncr.cordapp.states.asset.AssetProposalStatus
import com.r3.ncr.cordapp.states.asset.AssetState
import java.util.UUID
import net.corda.core.node.AppServiceHub
import net.corda.core.node.services.CordaService
import net.corda.core.node.services.queryBy
import net.corda.core.node.services.vault.Builder.equal
import net.corda.core.node.services.vault.QueryCriteria.VaultCustomQueryCriteria
import net.corda.core.serialization.SingletonSerializeAsToken

@CordaService
class AssetFinderService(private val serviceHub: AppServiceHub) : SingletonSerializeAsToken() {

    fun getAssetStateById(assetId: String): AssetState? {
        val inputCriteria = VaultCustomQueryCriteria(
            NcrSchemaV1.PersistentAsset::id.equal(UUID.fromString(assetId))
        )

        return serviceHub.vaultService.queryBy<AssetState>(inputCriteria).states.map { it.state.data }.singleOrNull()
    }

    fun getAssetProposalByAssetId(assetId: String): List<AssetProposalState> {
        val inputCriteria = VaultCustomQueryCriteria(
            NcrSchemaV1.PersistentAssetProposal::assetId.equal(UUID.fromString(assetId))
        ).and(VaultCustomQueryCriteria(
            NcrSchemaV1.PersistentAssetProposal::status.equal(AssetProposalStatus.Proposed)
        ))

        return serviceHub.vaultService.queryBy<AssetProposalState>(inputCriteria).states.map { it.state.data }
    }

}