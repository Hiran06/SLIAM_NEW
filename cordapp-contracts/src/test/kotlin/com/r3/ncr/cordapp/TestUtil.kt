package com.r3.ncr.cordapp

import com.r3.ncr.cordapp.states.asset.*
import com.r3.ncr.cordapp.states.contract.ContractState
import com.r3.ncr.cordapp.states.contract.ContractStatus
import net.corda.core.contracts.StateRef
import java.util.UUID
import net.corda.core.identity.Party
import java.time.LocalDateTime
import java.util.Random

data class AssetBuilder(

    val ncr: Party,
    val client: Party,
    var status: AssetStatus = AssetStatus.PendingApproval,
    var assetId: UUID = UUID.randomUUID(),
    var itemInstanceNbr: String = "R"+Random().nextInt(),
    val productId: String = "231-4158851",
    val serialNbr: String = "353-7431-63472-57",
    var customerId: UUID? = UUID.randomUUID(),
    var previousCustomerNbr: String? = null,
    var previousSiteNbr: String? = null,
    var serviceProviderId: UUID? = UUID.randomUUID(),
    var siteId: UUID? = UUID.randomUUID(),
    val softwareKeyId: String? = "v1.01",
    val retired: Boolean = false,
    var services: List<String> = listOf("235155","632521"),
    var contracts: List<String> = emptyList(),
    val atDestination: Boolean = false,

    val locationUpdated: Boolean = false,
    val contractUpdated: Boolean = false,
    val serviceUpdated: Boolean = false,
    val ownerUpdated: Boolean = false,

    var actionOwner: String = "NCR",
    val updatedAt: LocalDateTime = LocalDateTime.now()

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

    fun withCustomerId(customerId: UUID): AssetBuilder {
        this.customerId = customerId
        return this
    }

    fun withServiceProviderId(serviceProviderId: UUID): AssetBuilder {
        this.serviceProviderId = serviceProviderId
        return this
    }

    fun withSiteId(siteId: UUID): AssetBuilder {
        this.siteId = siteId
        return this
    }

    fun withContracts(contracts: List<String>): AssetBuilder {
        this.contracts = contracts
        return this
    }

    fun withServices(services: List<String>): AssetBuilder {
        this.services = services
        return this
    }

    fun withActionOwner(actionOwner: String): AssetBuilder{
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
            client = client
        )
    }
}

data class AssetDataBuilder(
    var assetId: UUID = UUID.randomUUID(),
    val itemInstanceNbr: String = "67575503",
    val productId: String = "G750-0140-0000",
    val serialNbr: String = "353-7431-63472-57",
    var customerId: UUID? = UUID.randomUUID(),
    var serviceProviderId: UUID? = UUID.randomUUID(),
    var siteId: UUID? = UUID.randomUUID(),
    val softwareKeyId: String? = "v1.01",
    val retired: Boolean = false,
    var services: List<String> = listOf("3462351","7544527"),
    var contracts: List<String> = emptyList(),
    val atDestination: Boolean = false
) {

    fun withAssetId(assetId: UUID): AssetDataBuilder {
        this.assetId = assetId
        return this
    }

    fun withCustomerId(customerId: UUID): AssetDataBuilder {
        this.customerId = customerId
        return this
    }

    fun withServiceProviderId(serviceProviderId: UUID): AssetDataBuilder {
        this.serviceProviderId = serviceProviderId
        return this
    }

    fun withSiteId(siteId: UUID): AssetDataBuilder {
        this.siteId = siteId
        return this
    }

    fun withContracts(contracts: List<String>): AssetDataBuilder {
        this.contracts = contracts
        return this
    }

    fun withServices(services: List<String>): AssetDataBuilder {
        this.services = services
        return this
    }

    fun build(): AssetData {
        return AssetData (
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
            atDestination = atDestination

        )
    }
}

data class AssetProposalStateBuilder(

    val ncr: Party,
    val client: Party,
    val proposer: Party,
    val proposee: Party,
    var assetStateRef: StateRef? = null,
    var status: AssetProposalStatus = AssetProposalStatus.Proposed,
    var assetId: UUID = UUID.randomUUID(),
    var serviceProviderId: UUID? = UUID.randomUUID(),
    var customerId: UUID? = UUID.randomUUID(),
    var siteId: UUID? = UUID.randomUUID(),
    val softwareKeyId: String? = "v1.01",
    val atDestination: Boolean = false,
    val retired: Boolean = false,
    val createdAt: LocalDateTime = LocalDateTime.now(),
    var updatedAt: LocalDateTime = LocalDateTime.now(),
    var services: List<String> = listOf("2351355", "5743644"),
    var contracts: List<String> = emptyList(),

    var rejectionReason: String? = null,
    var actionOwner: String = "NCR",
    val action: AssetProposalAction = AssetProposalAction.ISSUE

) {

    fun withAssetStateRef(assetStateRef: StateRef): AssetProposalStateBuilder {
        this.assetStateRef = assetStateRef
        return this
    }

    fun withStatus(status: AssetProposalStatus): AssetProposalStateBuilder {
        this.status = status
        return this
    }

    fun withAssetId(assetId: UUID): AssetProposalStateBuilder {
        this.assetId = assetId
        return this
    }

    fun withServiceProviderId(serviceProviderId: UUID): AssetProposalStateBuilder {
        this.serviceProviderId = serviceProviderId
        return this
    }

    fun withCustomerId(customerId: UUID): AssetProposalStateBuilder {
        this.customerId = customerId
        return this
    }

    fun withSiteId(siteId: UUID): AssetProposalStateBuilder {
        this.siteId = siteId
        return this
    }

    fun withContracts(contracts: List<String>): AssetProposalStateBuilder {
        this.contracts = contracts
        return this
    }

    fun withServices(services: List<String>): AssetProposalStateBuilder {
        this.services = services
        return this
    }

    fun withActionOwner(actionOwner: String): AssetProposalStateBuilder{
        this.actionOwner = actionOwner
        return this
    }

    fun withUpdatedAt(updatedAt: LocalDateTime): AssetProposalStateBuilder{
        this.updatedAt = updatedAt
        return this
    }

    fun withRejectionReason(rejectionReason: String): AssetProposalStateBuilder{
        this.rejectionReason = rejectionReason
        return this
    }


    fun build(): AssetProposalState {
        return AssetProposalState (
            assetStateRef = null,
            status = status,
            assetId = assetId,
            serviceProviderId = serviceProviderId,
            customerId = customerId,
            siteId = siteId,
            softwareKeyId = softwareKeyId,
            retired = retired,
            atDestination = atDestination,
            services= services,
            contracts = contracts,
            actionOwner = actionOwner,
            action = action,
            createdAt = createdAt,
            updatedAt = updatedAt,
            proposee = proposee,
            proposer = proposer
        )
    }
}

data class ContractStateBuilder (
    var status: ContractStatus = ContractStatus.PendingApproval,
    var contractId: UUID = UUID.randomUUID(),
    val contractNbr: String,
    var customerId: UUID = UUID.randomUUID(),
    var assets: List<String> = emptyList(),
    var services: List<String> = listOf("3426513", "531261"),

    var actionOwner: String,
    val updatedAt: LocalDateTime?,
    val assetUpdated: Boolean? = false,
    val serviceUpdated: Boolean? = false,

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

    fun withCustomerId(customerId: UUID): ContractStateBuilder {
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

    fun withActionOwner(actionOwner: String): ContractStateBuilder{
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
            contractNbr = contractNbr
        )
    }
}