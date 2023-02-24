package com.r3.ncr.cordapp.services.manawantoken

import com.r3.ncr.cordapp.schema.NcrSchemaV1
import com.r3.ncr.cordapp.states.BurnReason
import com.r3.ncr.cordapp.states.NcrToken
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
class ManawanTokenFinderService(private val serviceHub: AppServiceHub) : SingletonSerializeAsToken() {

    fun findStateAndRefById(id: UUID): StateAndRef<NcrToken> {
        val inputCriteria = VaultCustomQueryCriteria(
            NcrSchemaV1.PersistentNcrToken::uuid.equal(id)
        )
        return serviceHub.vaultService.queryBy<NcrToken>(inputCriteria).states.get(0)
    }

    fun findBurntBasisTokensIdForManawanToken(manawanToken: UUID): List<StateAndRef<BurnReason>> {
        val inputCriteria = VaultCustomQueryCriteria(
            builder {
                NcrSchemaV1.PersistentBurnReason::linkedManawanTokenId.equal(manawanToken)
            }
        )
        return serviceHub.vaultService.queryBy<BurnReason>(inputCriteria).states
    }
}