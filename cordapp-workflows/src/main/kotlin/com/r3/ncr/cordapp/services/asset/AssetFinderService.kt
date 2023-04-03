package com.r3.ncr.cordapp.services.asset

import com.r3.ncr.cordapp.schema.NcrSchemaV1
import com.r3.ncr.cordapp.states.asset.AssetState
import java.time.LocalDate
import java.util.UUID
import net.corda.core.contracts.StateAndRef
import net.corda.core.node.AppServiceHub
import net.corda.core.node.services.CordaService
import net.corda.core.node.services.queryBy
import net.corda.core.node.services.vault.Builder.equal
import net.corda.core.node.services.vault.QueryCriteria.VaultCustomQueryCriteria
import net.corda.core.node.services.vault.builder
import net.corda.core.serialization.SingletonSerializeAsToken

@CordaService
class AssetFinderService(private val serviceHub: AppServiceHub) : SingletonSerializeAsToken() {

    fun getAssetState(assetId: String): AssetState? {
        val inputCriteria = VaultCustomQueryCriteria(
            NcrSchemaV1.PersistentAsset::id.equal(UUID.fromString(assetId))
        )

        return serviceHub.vaultService.queryBy<AssetState>(inputCriteria).states.map { it.state.data }.singleOrNull()
    }

}