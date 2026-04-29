package com.r3.ncr.cordapp.services.contract

import com.r3.ncr.cordapp.flows.toBooleanVal
import com.r3.ncr.cordapp.schema.NcrSchemaV1
import com.r3.ncr.cordapp.states.contract.ContractState
import com.r3.ncr.cordapp.states.contract.ContractStatus
import java.util.UUID
import net.corda.core.node.AppServiceHub
import net.corda.core.node.services.CordaService
import net.corda.core.node.services.Vault
import net.corda.core.node.services.queryBy
import net.corda.core.node.services.vault.*
import net.corda.core.node.services.vault.Builder.equal
import net.corda.core.node.services.vault.QueryCriteria.VaultCustomQueryCriteria
import net.corda.core.serialization.SingletonSerializeAsToken

@CordaService
class ContractFinderService(private val serviceHub: AppServiceHub) : SingletonSerializeAsToken() {

    fun getContractState(contractId: String): ContractState? {
        val inputCriteria = VaultCustomQueryCriteria(
            NcrSchemaV1.PersistentContract::id.equal(UUID.fromString(contractId))
        )
        val unConsumedCriteria = QueryCriteria.VaultQueryCriteria(status = Vault.StateStatus.UNCONSUMED)
        return serviceHub.vaultService.queryBy<ContractState>(inputCriteria and unConsumedCriteria).states.map { it.state.data }
            .singleOrNull()
    }

    fun getContractByContractNbrAndModifier(contractNbr: String, contractModifier: String): ContractState? {
        val inputCriteria = VaultCustomQueryCriteria(
            NcrSchemaV1.PersistentContract::contractNbr.equal(contractNbr)
        ).and(
            VaultCustomQueryCriteria(
                NcrSchemaV1.PersistentContract::contractModifier.equal(contractModifier)
            )
        )
        val unConsumedCriteria = QueryCriteria.VaultQueryCriteria(status = Vault.StateStatus.UNCONSUMED)
        return serviceHub.vaultService.queryBy<ContractState>(inputCriteria and unConsumedCriteria).states.map { it.state.data }
            .singleOrNull()
    }

    fun findAllByFilter(
        filterMap: Map<String, String>, pageSpecification: PageSpecification,
        sortCriteria: Pair<String, String>?
    ): Vault.Page<ContractState> {
        var criteria: QueryCriteria = QueryCriteria.VaultQueryCriteria()

        val contractNbr = filterMap["contractNbr"]
        if (!contractNbr.isNullOrBlank()) {
            criteria = criteria.and(
                VaultCustomQueryCriteria(
                    NcrSchemaV1.PersistentContract::contractNbr.equal(contractNbr)
                )
            )
        }

        val contractModifier = filterMap["contractModifier"]
        if (!contractModifier.isNullOrBlank()) {
            criteria = criteria.and(
                VaultCustomQueryCriteria(
                    NcrSchemaV1.PersistentContract::contractModifier.equal(contractModifier)
                )
            )
        }

        val customerNbr = filterMap["customerNbr"]
        if (!customerNbr.isNullOrBlank()) {
            criteria = criteria.and(
                VaultCustomQueryCriteria(
                    NcrSchemaV1.PersistentContract::customerId.equal(customerNbr)
                )
            )
        }

        val status = filterMap["status"]
        if (!status.isNullOrBlank()) {
            criteria = criteria.and(
                VaultCustomQueryCriteria(
                    NcrSchemaV1.PersistentContract::status.equal(ContractStatus.valueOf(status))
                )
            )
        }

        val serviceUpdated = filterMap["serviceUpdated"]
        if (!serviceUpdated.isNullOrBlank()) {
            criteria = criteria.and(
                VaultCustomQueryCriteria(
                    NcrSchemaV1.PersistentContract::serviceUpdated.equal(serviceUpdated.toBooleanVal())
                )
            )
        }

        val assetUpdated = filterMap["assetUpdated"]
        if (!assetUpdated.isNullOrBlank()) {
            criteria = criteria.and(
                VaultCustomQueryCriteria(
                    NcrSchemaV1.PersistentContract::assetUpdated.equal(assetUpdated.toBooleanVal())
                )
            )
        }

        val autoUpdated = filterMap["autoUpdated"]
        if (!autoUpdated.isNullOrBlank()) {
            criteria = criteria.and(
                VaultCustomQueryCriteria(
                    NcrSchemaV1.PersistentContract::autoUpdated.equal(autoUpdated.toBooleanVal())
                )
            )
        }

        if(sortCriteria!=null){
            val sortDirection = if(sortCriteria.second.equals("ASC", true)) Sort.Direction.ASC else Sort.Direction.DESC
            val sortColumn = when (sortCriteria.first){
                "contractNbr" -> NcrSchemaV1.PersistentContract::contractNbr.name
                "contractModifier" -> NcrSchemaV1.PersistentContract::contractModifier.name
                "autoUpdated" -> NcrSchemaV1.PersistentContract::autoUpdated.name
                "assetUpdated" -> NcrSchemaV1.PersistentContract::assetUpdated.name
                "serviceUpdated" -> NcrSchemaV1.PersistentContract::serviceUpdated.name
                "status" -> NcrSchemaV1.PersistentContract::status.name
                "updatedAt" -> NcrSchemaV1.PersistentContract::updatedAt.name
                else -> NcrSchemaV1.PersistentContract::contractNbr.name
            }

            return serviceHub.vaultService.queryBy(
                criteria = criteria, paging = pageSpecification,
                sorting = Sort(
                    listOf(
                        Sort.SortColumn(
                            sortAttribute = SortAttribute.Custom(
                                NcrSchemaV1.PersistentContract::class.java,
                                sortColumn
                            ), direction = sortDirection
                        )
                    )
                )
            )
        }

        return serviceHub.vaultService.queryBy(
            criteria = criteria, paging = pageSpecification
        )
    }

    fun findHistoryByContractIdAndFilter(
        contractId: String, filterMap: Map<String, String>, pageSpecification: PageSpecification
    ): Vault.Page<ContractState> {
        val includedStatus = filterMap["include"]
        val stateStatus = if (!includedStatus.isNullOrBlank()) {
            when (includedStatus) {
                "all" -> Vault.StateStatus.ALL
                "consumed" -> Vault.StateStatus.CONSUMED
                else -> Vault.StateStatus.UNCONSUMED
            }
        } else {
            Vault.StateStatus.UNCONSUMED
        }

        var customQueryCriteria: QueryCriteria =
            VaultCustomQueryCriteria(NcrSchemaV1.PersistentContract::id.equal(UUID.fromString(contractId)), stateStatus)

        val customerId = filterMap["customerId"]
        if (!customerId.isNullOrBlank()) {
            customQueryCriteria = customQueryCriteria.and(
                VaultCustomQueryCriteria(
                    NcrSchemaV1.PersistentContract::customerId.equal(customerId), stateStatus
                )
            )
        }

        val status = filterMap["status"]
        if (!status.isNullOrBlank()) {
            customQueryCriteria = customQueryCriteria.and(
                VaultCustomQueryCriteria(
                    NcrSchemaV1.PersistentContract::status.equal(ContractStatus.valueOf(status)), stateStatus
                )
            )
        }

        val serviceUpdated = filterMap["serviceUpdated"]
        if (!serviceUpdated.isNullOrBlank()) {
            customQueryCriteria = customQueryCriteria.and(
                VaultCustomQueryCriteria(
                    NcrSchemaV1.PersistentContract::serviceUpdated.equal(serviceUpdated.toBooleanVal()), stateStatus
                )
            )
        }

        val assetUpdated = filterMap["assetUpdated"]
        if (!assetUpdated.isNullOrBlank()) {
            customQueryCriteria = customQueryCriteria.and(
                VaultCustomQueryCriteria(
                    NcrSchemaV1.PersistentContract::assetUpdated.equal(assetUpdated.toBooleanVal()), stateStatus
                )
            )
        }

        val autoUpdated = filterMap["autoUpdated"]
        if (!autoUpdated.isNullOrBlank()) {
            customQueryCriteria = customQueryCriteria.and(
                VaultCustomQueryCriteria(
                    NcrSchemaV1.PersistentContract::autoUpdated.equal(autoUpdated.toBooleanVal()), stateStatus
                )
            )
        }

        return serviceHub.vaultService.queryBy(
            criteria = QueryCriteria.VaultQueryCriteria(status = Vault.StateStatus.ALL).and(customQueryCriteria),
            paging = pageSpecification,
            sorting = Sort(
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