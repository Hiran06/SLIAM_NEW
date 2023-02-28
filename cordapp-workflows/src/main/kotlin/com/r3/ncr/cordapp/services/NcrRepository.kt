package com.r3.ncr.cordapp.services

import com.r3.ncr.cordapp.schema.NcrSchemaV1
import com.r3.ncr.cordapp.states.Asset
import kotlin.reflect.KProperty1
import net.corda.core.contracts.ContractState
import net.corda.core.contracts.StateAndRef
import net.corda.core.node.AppServiceHub
import net.corda.core.node.services.CordaService
import net.corda.core.node.services.Vault
import net.corda.core.node.services.queryBy
import net.corda.core.node.services.vault.Builder.equal
import net.corda.core.node.services.vault.Builder.notNull
import net.corda.core.node.services.vault.PageSpecification
import net.corda.core.node.services.vault.QueryCriteria
import net.corda.core.node.services.vault.builder
import net.corda.core.schemas.PersistentState
import net.corda.core.schemas.QueryableState
import net.corda.core.serialization.SingletonSerializeAsToken

@CordaService
class NcrRepository(val serviceHub: AppServiceHub) : SingletonSerializeAsToken() {

    fun findAllAssetStateAndRef(): List<StateAndRef<Asset>> = queryAll()

    inline fun <reified S : QueryableState, T : PersistentState, V : Any> customQuerySingle(
        column: KProperty1<T, V?>,
        value: V
    ): StateAndRef<S>? {
        val expression = builder { column.equal(value, false) }
        val criteria = QueryCriteria.VaultCustomQueryCriteria(expression = expression)
        return querySingle(criteria)
    }

    inline fun <reified S : ContractState> querySingle(criteria: QueryCriteria): StateAndRef<S>? =
        serviceHub.vaultService
            .queryBy<S>(criteria, paging = PageSpecification(1, 2))
            .states.singleOrNull()

    inline fun <reified S : ContractState> queryAll(
        criteria: QueryCriteria = QueryCriteria.VaultQueryCriteria(Vault.StateStatus.UNCONSUMED)
    ): List<StateAndRef<S>> = serviceHub.vaultService.queryBy<S>(criteria = criteria).states

}