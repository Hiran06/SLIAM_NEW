package com.r3.ncr.cordapp.services.contract

import com.r3.ncr.cordapp.schema.NcrSchemaV1
import com.r3.ncr.cordapp.states.asset.AssetState
import com.r3.ncr.cordapp.states.contract.ContractState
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
class ContractFinderService(private val serviceHub: AppServiceHub) : SingletonSerializeAsToken() {

    fun getContractState(contractId: String): ContractState? {
        val inputCriteria = VaultCustomQueryCriteria(
            NcrSchemaV1.PersistentContract::id.equal(UUID.fromString(contractId))
        )

        return serviceHub.vaultService.queryBy<ContractState>(inputCriteria).states.map { it.state.data }.singleOrNull()
    }

}