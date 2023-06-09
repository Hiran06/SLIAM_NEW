package com.r3.ncr.cordapp.services

import com.r3.ncr.cordapp.schema.NcrSchemaV1
import com.r3.ncr.cordapp.states.asset.AssetProposalState
import com.r3.ncr.cordapp.states.asset.AssetProposalStatus
import com.r3.ncr.cordapp.states.asset.AssetState
import kotlin.reflect.KProperty1
import net.corda.core.contracts.ContractState
import net.corda.core.contracts.StateAndRef
import net.corda.core.node.AppServiceHub
import net.corda.core.node.services.CordaService
import net.corda.core.node.services.Vault
import net.corda.core.node.services.queryBy
import net.corda.core.node.services.vault.PageSpecification
import net.corda.core.node.services.vault.QueryCriteria
import net.corda.core.node.services.vault.builder
import net.corda.core.node.services.vault.Builder.equal
import net.corda.core.node.services.vault.Builder.notEqual
import net.corda.core.schemas.PersistentState
import net.corda.core.schemas.QueryableState
import net.corda.core.serialization.SingletonSerializeAsToken
import java.util.*

@CordaService
class LedgerRepository(val serviceHub: AppServiceHub) : SingletonSerializeAsToken() {

    fun findAllAssetProposalStateAndRef(): List<StateAndRef<AssetProposalState>> = queryAll()

    fun findAllContractStateAndRef(): List<StateAndRef<com.r3.ncr.cordapp.states.contract.ContractState>> = queryAll()

    fun findStateAndRefByAssetProposalId(proposalId: UUID): StateAndRef<AssetProposalState>? =
        customQuerySingle(NcrSchemaV1.PersistentAssetProposal::id, proposalId)

    fun findStateAndRefByAssetId(assetId: UUID): StateAndRef<AssetState>? =
        customQuerySingle(NcrSchemaV1.PersistentAsset::id, assetId)

    fun findStateAndRefByContractId(contractId: UUID): StateAndRef<com.r3.ncr.cordapp.states.contract.ContractState>? =
        customQuerySingle(NcrSchemaV1.PersistentContract::id, contractId)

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

    fun isPendingAssetProposalExist(assetId: UUID, excludeProposalId: UUID? = null): Boolean {
        var criteria: QueryCriteria =
            QueryCriteria.VaultCustomQueryCriteria(NcrSchemaV1.PersistentAssetProposal::assetId.equal(assetId))
                .and(
                    QueryCriteria.VaultCustomQueryCriteria(
                        NcrSchemaV1.PersistentAssetProposal::status.equal(
                            AssetProposalStatus.Proposed
                        )
                    )
                )

        if (excludeProposalId != null) {
            criteria = criteria.and(
                QueryCriteria.VaultCustomQueryCriteria(
                    NcrSchemaV1.PersistentAssetProposal::id.notEqual(excludeProposalId)
                )
            )
        }

        val states = serviceHub.vaultService.queryBy<AssetProposalState>(
            criteria,
            paging = PageSpecification(1, 1)
        ).states
        return states.isNotEmpty()
    }

    fun findAssetStateAndRefByItemInstanceNbr(itemInstanceNbr: String): StateAndRef<AssetState>? {
        return querySingle(
            QueryCriteria.VaultCustomQueryCriteria(NcrSchemaV1.PersistentAsset::itemInstanceNbr.equal(itemInstanceNbr))
                .and(QueryCriteria.VaultQueryCriteria(Vault.StateStatus.UNCONSUMED))
        )
    }

    fun findContractStateAndRefByContractNbrAndModifier(
        contractNbr: String,
        contractModifier: String
    ): StateAndRef<com.r3.ncr.cordapp.states.contract.ContractState>? {
        return querySingle(
            QueryCriteria.VaultCustomQueryCriteria(NcrSchemaV1.PersistentContract::contractNbr.equal(contractNbr))
                .and(
                    QueryCriteria.VaultCustomQueryCriteria(
                        NcrSchemaV1.PersistentContract::contractModifier.equal(
                            contractModifier
                        )
                    )
                )
                .and(QueryCriteria.VaultQueryCriteria(Vault.StateStatus.UNCONSUMED))
        )
    }

}