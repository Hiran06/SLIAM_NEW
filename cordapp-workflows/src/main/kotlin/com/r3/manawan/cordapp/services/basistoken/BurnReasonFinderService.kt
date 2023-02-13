package com.r3.manawan.cordapp.services.basistoken

import com.r3.manawan.cordapp.schema.ManawanSchemaV1
import com.r3.manawan.cordapp.states.BurnReason
import java.util.UUID
import net.corda.core.node.AppServiceHub
import net.corda.core.node.services.CordaService
import net.corda.core.node.services.queryBy
import net.corda.core.node.services.vault.Builder.equal
import net.corda.core.node.services.vault.QueryCriteria.VaultCustomQueryCriteria
import net.corda.core.serialization.SingletonSerializeAsToken

@CordaService
class BurnReasonFinderService(private val serviceHub: AppServiceHub) : SingletonSerializeAsToken() {

    fun getBurnReasonState(tokenId: String): BurnReason? {
        val inputCriteria = VaultCustomQueryCriteria(
            ManawanSchemaV1.PersistentBurnReason::basisTokenId.equal(UUID.fromString(tokenId))
        )

        return serviceHub.vaultService.queryBy<BurnReason>(inputCriteria).states.map { it.state.data }.singleOrNull()
    }
}