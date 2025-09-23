package com.r3.ncr.cordapp

import com.r3.ncr.cordapp.states.asset.*
import com.r3.ncr.cordapp.states.contract.*
import net.corda.core.contracts.StateRef
import java.util.UUID
import net.corda.core.identity.Party
import java.time.LocalDateTime

data class AssetDataBuilder(
    val itemInstanceNbr: String = "65158851",
    val productId: String = "23-64158851",
    val serialNbr: String = "3535-7431-3472",
    var customerId: String? = "574",
    var siteId: String? = "46252332",
    val softwareKeyId: String? = "v1.01",
    val retired: Boolean = false,
    var services: List<String> = listOf("43734523","2235156"),
    var contracts: List<ContractUniqueId> = emptyList(),
    val atDestination: Boolean = false,
    val evolvedBy: String = "0",
    val country: String = "US"
) {

    fun withCustomerId(customerId: String): AssetDataBuilder {
        this.customerId = customerId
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

data class ContractDataBuilder(
    val contractNbr: String = "1556935",
    val contractModifier: String = "R19",
    var status: ContractStatus = ContractStatus.ACTIVE,
    val autoUpdated: Boolean = false,
    var assets: List<ContractAssetRecord> = emptyList(),
    var services: List<String> = emptyList(),
    var customerId: String = "574",
    var serviceProviderId: UUID? = UUID.randomUUID(),
    val evolvedBy: String = "0"
) {

    fun withCustomerId(customerId: String): ContractDataBuilder {
        this.customerId = customerId
        return this
    }

    fun withStatus(status: ContractStatus): ContractDataBuilder {
        this.status = status
        return this
    }

    fun withAssets(assets: List<ContractAssetRecord>): ContractDataBuilder {
        this.assets = assets
        return this
    }

    fun withServices(services: List<String>): ContractDataBuilder {
        this.services = services
        return this
    }

    fun build(): ContractData {
        return ContractData (
            status = status,
            contractNbr = contractNbr,
            contractModifier = contractModifier,
            customerId = customerId,
            autoUpdated = autoUpdated,
            services= services,
            evolvedBy = evolvedBy,
            category = ContractCategory.SERVICE
        )
    }
}

data class AssetStateBuilder(

    val ncr: Party,
    val client: Party,
    var status: AssetStatus = AssetStatus.Initialized,
    var assetId: UUID = UUID.randomUUID(),
    val productId: String = "231-4158851",
    val serialNbr: String = "353-7431-63472-57",
    val itemInstanceNbr: String = "67575502",
    var customerId: String? = "574",
    var serviceProviderId: UUID? = UUID.randomUUID(),
    var siteId: String? = "2365315",
    val softwareKeyId: String? = "v1.01",
    val retired: Boolean = false,
    var services: List<String> = listOf("323513","136153"),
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

    fun withStatus(status: AssetStatus): AssetStateBuilder {
        this.status = status
        return this
    }

    fun withAssetId(assetId: UUID): AssetStateBuilder {
        this.assetId = assetId
        return this
    }

    fun withCustomerId(customerId: String): AssetStateBuilder {
        this.customerId = customerId
        return this
    }

    fun withServiceProviderId(serviceProviderId: UUID): AssetStateBuilder {
        this.serviceProviderId = serviceProviderId
        return this
    }

    fun withSiteId(siteId: String): AssetStateBuilder {
        this.siteId = siteId
        return this
    }

    fun withContracts(contracts: List<ContractUniqueId>): AssetStateBuilder {
        this.contracts = contracts
        return this
    }

    fun withServices(services: List<String>): AssetStateBuilder {
        this.services = services
        return this
    }

    fun withActionOwner(actionOwner: Party): AssetStateBuilder{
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

data class ContractStateBuilder (
    var status: ContractStatus = ContractStatus.ACTIVE,
    var contractId: UUID = UUID.randomUUID(),
    val contractNbr: String,
    val contractModifier: String,
    var customerId: String = "574",
    var assets: List<String> = emptyList(),
    var services: List<String> = listOf("4265132", "6325137"),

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

    fun withAssets(assets: List<String>): ContractStateBuilder {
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