package com.r3.ncr.cordapp.services

import com.r3.ncr.cordapp.schema.NcrSchemaV1
import com.r3.ncr.cordapp.states.asset.AssetState
import com.r3.ncr.cordapp.states.service.ServiceState
import net.corda.core.contracts.ContractState
import net.corda.core.contracts.StateAndRef
import net.corda.core.node.AppServiceHub
import net.corda.core.node.services.CordaService
import net.corda.core.node.services.Vault
import net.corda.core.node.services.queryBy
import net.corda.core.node.services.vault.Builder.equal
import net.corda.core.node.services.vault.Builder.`in`
import net.corda.core.node.services.vault.PageSpecification
import net.corda.core.node.services.vault.QueryCriteria
import net.corda.core.node.services.vault.builder
import net.corda.core.schemas.PersistentState
import net.corda.core.schemas.QueryableState
import net.corda.core.serialization.SingletonSerializeAsToken
import java.util.*
import kotlin.reflect.KProperty1

@CordaService
class LedgerRepository(val serviceHub: AppServiceHub) : SingletonSerializeAsToken() {

    //used in asset proposal flows, to be removed later
    fun findStateAndRefByAssetId(assetId: UUID): StateAndRef<AssetState>? =
        customQuerySingle(NcrSchemaV1.PersistentAsset::id, assetId)

    fun findStateAndRefByContractId(contractId: UUID): StateAndRef<com.r3.ncr.cordapp.states.contract.ContractState>? =
        customQuerySingle(NcrSchemaV1.PersistentContract::id, contractId)

    private inline fun <reified S : QueryableState, T : PersistentState, V : Any> customQuerySingle(
        column: KProperty1<T, V?>, value: V
    ): StateAndRef<S>? {
        val expression = builder { column.equal(value, false) }
        val criteria = QueryCriteria.VaultCustomQueryCriteria(expression = expression)
        return querySingle(criteria)
    }

    inline fun <reified S : ContractState> querySingle(criteria: QueryCriteria): StateAndRef<S>? =
        serviceHub.vaultService.queryBy<S>(criteria, paging = PageSpecification(1, 2)).states.singleOrNull()

    inline fun <reified S : ContractState> queryAll(
        criteria: QueryCriteria = QueryCriteria.VaultQueryCriteria(Vault.StateStatus.UNCONSUMED)
    ): List<StateAndRef<S>> = serviceHub.vaultService.queryBy<S>(criteria = criteria).states

    fun findAssetStateAndRefByItemInstanceNbr(itemInstanceNbr: String): StateAndRef<AssetState>? {
        return querySingle(
            QueryCriteria.VaultCustomQueryCriteria(NcrSchemaV1.PersistentAsset::itemInstanceNbr.equal(itemInstanceNbr))
                .and(QueryCriteria.VaultQueryCriteria(Vault.StateStatus.UNCONSUMED))
        )
    }

    fun findContractStateAndRefByContractNbrAndModifier(
        contractNbr: String, contractModifier: String
    ): StateAndRef<com.r3.ncr.cordapp.states.contract.ContractState>? {
        return querySingle(
            QueryCriteria.VaultCustomQueryCriteria(NcrSchemaV1.PersistentContract::contractNbr.equal(contractNbr)).and(
                QueryCriteria.VaultCustomQueryCriteria(
                    NcrSchemaV1.PersistentContract::contractModifier.equal(
                        contractModifier
                    )
                )
            )
        )
    }


    fun findAssetStatesByItemInstanceNbrs(
        itemInstanceNbrs: List<String>
    ): Map<String, StateAndRef<AssetState>> {

        if (itemInstanceNbrs.isEmpty()) return emptyMap()

        val criteria = QueryCriteria.VaultCustomQueryCriteria(
            NcrSchemaV1.PersistentAsset::itemInstanceNbr.`in`(itemInstanceNbrs)
        ).and(
            QueryCriteria.VaultQueryCriteria(Vault.StateStatus.UNCONSUMED)
        )

        val results = serviceHub.vaultService
            .queryBy(AssetState::class.java, criteria, paging = PageSpecification(1, itemInstanceNbrs.size))
            .states

        return results.associateBy {
            it.state.data.itemInstanceNbr
        }
    }

    fun findServiceStatesBySubLineNbrs(
        subLineNbrs: List<String>
    ): List<StateAndRef<ServiceState>> {
        if (subLineNbrs.isEmpty()) return emptyList()

        val criteria = QueryCriteria.VaultCustomQueryCriteria(
            NcrSchemaV1.PersistentService::subLineNbr.`in`(subLineNbrs)
        ).and(
            QueryCriteria.VaultQueryCriteria(Vault.StateStatus.UNCONSUMED)
        )

        val results = serviceHub.vaultService
            .queryBy(ServiceState::class.java, criteria, paging = PageSpecification(1, subLineNbrs.size))
            .states

        return results
    }

    fun findServiceStatesByContractAndSubLineNbrs(
        serviceKeys: List<Pair<String, String>>
    ): Map<Pair<String, String>, StateAndRef<ServiceState>> {
        if (serviceKeys.isEmpty()) return emptyMap()

        val subLineNbrs = serviceKeys.map { it.second }.distinct()
        
        val criteria = QueryCriteria.VaultCustomQueryCriteria(
            NcrSchemaV1.PersistentService::subLineNbr.`in`(subLineNbrs)
        ).and(
            QueryCriteria.VaultQueryCriteria(Vault.StateStatus.UNCONSUMED)
        )

        val results = serviceHub.vaultService
            .queryBy(ServiceState::class.java, criteria, paging = PageSpecification(1, subLineNbrs.size * 2))
            .states

        return results.associateBy {
            Pair(it.state.data.contractIdentifier, it.state.data.subLineNbr)
        }
    }

    fun findServiceStatesBySerialNbr(serialNbr: String): List<StateAndRef<ServiceState>> {
        val criteria = QueryCriteria.VaultCustomQueryCriteria(
            NcrSchemaV1.PersistentService::serialNbr.equal(serialNbr)
        ).and(
            QueryCriteria.VaultQueryCriteria(Vault.StateStatus.UNCONSUMED)
        )

        return serviceHub.vaultService
            .queryBy(ServiceState::class.java, criteria)
            .states
    }

    fun findServiceStatesByAsset(
        serialNbr: String,
        pageSpecification: PageSpecification = PageSpecification(pageNumber = 1, pageSize = 200)
    ): Vault.Page<ServiceState> {
        val criteria = QueryCriteria.VaultCustomQueryCriteria(
            NcrSchemaV1.PersistentService::serialNbr.equal(serialNbr)
        ).and(
            QueryCriteria.VaultQueryCriteria(Vault.StateStatus.UNCONSUMED)
        )

        return serviceHub.vaultService.queryBy(
            ServiceState::class.java, criteria, paging = pageSpecification
        )
    }
}