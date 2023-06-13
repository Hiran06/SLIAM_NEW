package com.r3.ncr.cordapp.services.contract

import com.r3.ncr.cordapp.flows.toBooleanVal
import com.r3.ncr.cordapp.schema.NcrSchemaV1
import com.r3.ncr.cordapp.states.asset.AssetState
import com.r3.ncr.cordapp.states.asset.AssetStatus
import com.r3.ncr.cordapp.states.contract.ContractState
import java.time.LocalDate
import java.util.UUID
import net.corda.core.contracts.StateAndRef
import net.corda.core.node.AppServiceHub
import net.corda.core.node.services.CordaService
import net.corda.core.node.services.Vault
import net.corda.core.node.services.queryBy
import net.corda.core.node.services.vault.Builder.equal
import net.corda.core.node.services.vault.QueryCriteria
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

    fun findHistoryByContractIdAndFilter(contractId: String, filterMap: Map<String, String>): List<ContractState> {
        var criteria: QueryCriteria = QueryCriteria.VaultQueryCriteria(status = Vault.StateStatus.ALL)
            .and(VaultCustomQueryCriteria(NcrSchemaV1.PersistentContract::id.equal(UUID.fromString(contractId))))

        val customerId = filterMap["customerId"]
        if (!customerId.isNullOrBlank()){
            criteria = criteria.and(
                VaultCustomQueryCriteria(
                    NcrSchemaV1.PersistentContract::customerId.equal(customerId)
                )
            )
        }

        val status = filterMap["status"]
        if (!status.isNullOrBlank()){
            criteria = criteria.and(
                VaultCustomQueryCriteria(
                    NcrSchemaV1.PersistentContract::status.equal(AssetStatus.valueOf(status!!))
                )
            )
        }

        val serviceUpdated = filterMap["serviceUpdated"]
        if (!serviceUpdated.isNullOrBlank()){
            criteria = criteria.and(
                VaultCustomQueryCriteria(
                    NcrSchemaV1.PersistentContract::serviceUpdated.equal(serviceUpdated!!.toBooleanVal())
                )
            )
        }

        val assetUpdated = filterMap["assetUpdated"]
        if (!assetUpdated.isNullOrBlank()){
            criteria = criteria.and(
                VaultCustomQueryCriteria(
                    NcrSchemaV1.PersistentContract::assetUpdated.equal(assetUpdated!!.toBooleanVal())
                )
            )
        }

        val autoUpdated = filterMap["autoUpdated"]
        if (!autoUpdated.isNullOrBlank()){
            criteria = criteria.and(
                VaultCustomQueryCriteria(
                    NcrSchemaV1.PersistentContract::autoUpdated.equal(autoUpdated!!.toBooleanVal())
                )
            )
        }

        return serviceHub.vaultService.queryBy<ContractState>(criteria).states.map { it.state.data }
    }

}