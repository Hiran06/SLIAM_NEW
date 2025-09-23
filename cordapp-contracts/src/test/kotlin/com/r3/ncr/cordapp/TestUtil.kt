package com.r3.ncr.cordapp

import com.r3.ncr.cordapp.states.asset.*
import com.r3.ncr.cordapp.states.contract.ContractAssetRecord
import com.r3.ncr.cordapp.states.contract.ContractCategory
import com.r3.ncr.cordapp.states.contract.ContractState
import com.r3.ncr.cordapp.states.contract.ContractStatus
import net.corda.core.contracts.StateRef
import java.util.UUID
import net.corda.core.identity.Party
import java.time.LocalDate
import java.time.LocalDateTime
import java.util.Random

data class AssetBuilder(

    val ncr: Party,
    val client: Party,
    var status: AssetStatus = AssetStatus.Initialized,
    var assetId: UUID = UUID.randomUUID(),
    var itemInstanceNbr: String = "R"+Random().nextInt(),
    val productId: String = "231-4158851",
    val serialNbr: String = "353-7431-63472-57",
    var customerId: String? = "574",
    var previousCustomerNbr: String? = null,
    var previousSiteNbr: String? = null,
    var serviceProviderId: UUID? = UUID.randomUUID(),
    var siteId: String? = "2356236",
    val softwareKeyId: String? = "v1.01",
    val retired: Boolean = false,
    var services: List<String> = listOf("235155","632521"),
    var contracts: List<ContractUniqueId> = emptyList(),
    val atDestination: Boolean = false,

    val locationUpdated: Boolean = false,
    val contractUpdated: Boolean = false,
    val serviceUpdated: Boolean = false,
    val ownerUpdated: Boolean = false,

    var actionOwner: Party,
    val updatedAt: LocalDateTime = LocalDateTime.now(),
    val evolvedBy: String = "0"

) {

    fun withStatus(status: AssetStatus): AssetBuilder {
        this.status = status
        return this
    }

    fun withItemInstanceNbr(itemInstanceNbr: String): AssetBuilder {
        this.itemInstanceNbr = itemInstanceNbr
        return this
    }

    fun withAssetId(assetId: UUID): AssetBuilder {
        this.assetId = assetId
        return this
    }

    fun withCustomerId(customerId: String): AssetBuilder {
        this.customerId = customerId
        return this
    }

    fun withServiceProviderId(serviceProviderId: UUID): AssetBuilder {
        this.serviceProviderId = serviceProviderId
        return this
    }

    fun withSiteId(siteId: String): AssetBuilder {
        this.siteId = siteId
        return this
    }

    fun withContracts(contracts: List<ContractUniqueId>): AssetBuilder {
        this.contracts = contracts
        return this
    }

    fun withServices(services: List<String>): AssetBuilder {
        this.services = services
        return this
    }

    fun withActionOwner(actionOwner: Party): AssetBuilder{
        this.actionOwner = actionOwner
        return this
    }

    fun build(): AssetState {
        return AssetState (
            status = status,
            assetId = assetId,
            itemInstanceNbr = itemInstanceNbr,
            productId = productId,
            serialNbr = serialNbr,
            customerId = customerId,
            previousCustomerNbr = previousCustomerNbr,
            previousSiteNbr = previousSiteNbr,
            serviceProviderId = serviceProviderId,
            siteId = siteId,
            softwareKeyId = softwareKeyId,
            retired = retired,
            services= services,
            contracts = contracts,
            locationUpdated = locationUpdated,
            atDestination = atDestination,
            contractUpdated = contractUpdated,
            serviceUpdated = serviceUpdated,
            ownerUpdated = ownerUpdated,
            actionOwner = actionOwner,
            updatedAt = updatedAt,
            ncr = ncr,
            client = client,
            evolvedBy = evolvedBy,
            ibStatus = IBStatus.I
        )
    }
}

data class AssetDataBuilder(
    var assetId: UUID = UUID.randomUUID(),
    val itemInstanceNbr: String = "67575503",
    val productId: String = "G750-0140-0000",
    val serialNbr: String = "353-7431-63472-57",
    var customerId: String? = "574",
    var serviceProviderId: UUID? = UUID.randomUUID(),
    var siteId: String? = "23653266",
    val softwareKeyId: String? = "v1.01",
    val retired: Boolean = false,
    var services: List<String> = listOf("3462351","7544527"),
    var contracts: List<ContractUniqueId> = emptyList(),
    val atDestination: Boolean = false,
    val evolvedBy: String = "0",
    val country: String = "US"
) {

    fun withAssetId(assetId: UUID): AssetDataBuilder {
        this.assetId = assetId
        return this
    }

    fun withCustomerId(customerId: String): AssetDataBuilder {
        this.customerId = customerId
        return this
    }

    fun withServiceProviderId(serviceProviderId: UUID): AssetDataBuilder {
        this.serviceProviderId = serviceProviderId
        return this
    }

    fun withSiteId(siteId: String): AssetDataBuilder {
        this.siteId = siteId
        return this
    }

    fun withContracts(contracts: List<ContractUniqueId>): AssetDataBuilder {
        this.contracts = contracts
        return this
    }

    fun withServices(services: List<String>): AssetDataBuilder {
        this.services = services
        return this
    }

    fun build(): AssetData {
        return AssetData (
            itemInstanceNbr = itemInstanceNbr,
            productId = productId,
            serialNbr = serialNbr,
            customerId = customerId,
            assetClass = productId.split("-")[0],
            siteId = siteId,
            softwareKeyId = softwareKeyId,
            retired = retired,
            services= services,
            contracts = contracts,
            atDestination = atDestination,
            evolvedBy = evolvedBy,
            country = country,
            ibStatus = IBStatus.I
        )
    }
}

data class ContractStateBuilder (
    var status: ContractStatus = ContractStatus.ACTIVE,
    var contractId: UUID = UUID.randomUUID(),
    val contractNbr: String = "1009375",
    val contractModifier: String = "R01",
    var customerId: String = "574",
    var assets: List<ContractAssetRecord> = listOf(ContractAssetRecord(assetId = UUID.randomUUID().toString(), endDate = LocalDate.now(), itemInstanceNbr="34262468", status = AssetServiceStatus.ACTIVE)),
    var services: List<String> = listOf("9527-SERV-0324", "9680-3003-5859"),

    var actionOwner: Party,
    val updatedAt: LocalDateTime = LocalDateTime.now(),
    val evolvedBy: String = "0",
    val assetUpdated: Boolean = false,
    val serviceUpdated: Boolean = false,

    val ncr: Party,
    val client: Party

){
    fun withStatus(status: ContractStatus): ContractStateBuilder {
        this.status = status
        return this
    }

    fun withContractId(contractId: UUID): ContractStateBuilder {
        this.contractId = contractId
        return this
    }

    fun withCustomerId(customerId: String): ContractStateBuilder {
        this.customerId = customerId
        return this
    }

    fun withAssets(assets: List<ContractAssetRecord>): ContractStateBuilder {
        this.assets = assets
        return this
    }

    fun withServices(services: List<String>): ContractStateBuilder {
        this.services = services
        return this
    }

    fun withActionOwner(actionOwner: Party): ContractStateBuilder{
        this.actionOwner = actionOwner
        return this
    }

    fun build(): ContractState {
        return ContractState (
            status = status,
            customerId = customerId,
            services= services,
            assets = assets,
            serviceUpdated = serviceUpdated,
            actionOwner = actionOwner,
            updatedAt = updatedAt,
            ncr = ncr,
            client = client,
            contractId = contractId,
            contractNbr = contractNbr,
            contractModifier = contractModifier,
            evolvedBy = evolvedBy,
            category = ContractCategory.SERVICE
        )
    }
}