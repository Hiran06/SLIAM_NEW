package com.r3.ncr.api.dto

import com.fasterxml.jackson.annotation.JsonInclude
import com.r3.ncr.api.model.*
import com.r3.ncr.api.model.enum.AssetType
import com.r3.ncr.cordapp.states.asset.AssetProposalStatus
import com.r3.ncr.cordapp.states.asset.AssetStatus
import java.time.LocalDateTime

@JsonInclude(JsonInclude.Include.NON_NULL)
data class AssetDto(

    val id: String? = null,
    val assetType: AssetType? = AssetType.ATM,
    val itemInstance: String?,
    val manufacturer: String?,
    val productId: String?,
    val serialNbr: String?,
    val softwareKeyId: String?,
    val owner: String?,
    val retired: Boolean?,
    val status: AssetStatus? = AssetStatus.PendingApproval,
    val atDestination: Boolean?,
    val createdBy: String? = null,
    val updatedBy: String? = null,
    val createdAt: LocalDateTime? = null,
    val updatedAt: LocalDateTime? = null,
    val active: Boolean?,
    val customer: CustomerDto? = null,
    val serviceProvider: ServiceProviderDto? = null,
    val site: SiteDto? = null,
    val scanLatitude: String? = null,
    val scanLongitude: String? = null,
    val contracts: List<ContractDto> = emptyList(),
    val services: List<EntitlementDto> = emptyList(),
    val ledgerId: String? = null,

    val actionRequired: Boolean? = false,
    val locationMismatched: Boolean? = false,
    val serviceMismatched: Boolean? = false,
    val mismatchedContractNos: List<String>? = null,
    val missingAttributes: List<String>? = null,

    val proposalId: String? = null,
    val proposalStatus: AssetProposalStatus? = null,
    val proposalRejectionReason: String? = null

    ) {
    constructor(id: String?, itemInstance: String?, productId: String?, serialNbr: String?, softwareKeyId: String?) : this(
        id = id,
        itemInstance = itemInstance,
        manufacturer = "",
        productId = productId,
        serialNbr = serialNbr,
        softwareKeyId = softwareKeyId,
        owner = "",
        retired = null,
        status = AssetStatus.PendingApproval,
        atDestination = null,
        active = null,
        customer = null,
        serviceProvider = null,
        site = null,
        contracts = emptyList(),
        services = emptyList()
    )

    constructor(id: String?, itemInstance: String?, productId: String?, serialNbr: String?) : this(id, itemInstance, productId, serialNbr, "")
    constructor(productId: String?, serialNbr: String?) : this("", "", productId, serialNbr, "")
    constructor(id: String?) : this(id, null, null, null, null)
}

fun AssetDto.toModel(createdBy: String) = Asset(
    id = id,
    assetType = assetType,
    itemInstance = itemInstance!!,
    manufacturer = manufacturer!!,
    productId = productId!!,
    serialNbr = serialNbr!!,
    softwareKeyId = softwareKeyId,
    owner = owner,
    isretired = retired!!,
    status = status!!,
    atDestination = atDestination,
    createdBy = createdBy,
    updatedBy = createdBy,
    createdAt = createdAt ?: LocalDateTime.now(),
    updatedAt = updatedAt ?: LocalDateTime.now(),
    isactive = active!!,
    isdeleted = false,
    scanLatitude = scanLatitude,
    scanLongitude = scanLongitude,
    customer = customer?.id?.let{Customer(id = customer.id)},
    serviceProvider = serviceProvider?.id?.let{ServiceProvider(id = serviceProvider.id)},
    site = if(site?.id != null && customer?.id != null) { Site(id = site.id) } else { site?.toModel(createdBy, customer?.id!!) },
    entitlements = services.map{Entitlement(it.id, it.serviceCategory, null, id)}.toMutableSet() ?: mutableSetOf()
)

fun Asset.toAssetDto(): AssetDto {
    return AssetDto(
        id = id,
        assetType = assetType,
        itemInstance = itemInstance,
        manufacturer = manufacturer,
        productId = productId,
        serialNbr = serialNbr,
        softwareKeyId = softwareKeyId,
        owner = owner,
        retired = isretired,
        status = status,
        atDestination = atDestination,
        createdBy = createdBy,
        updatedBy = createdBy,
        createdAt = createdAt,
        updatedAt = updatedAt,
        active = isactive,
        customer = customer?.let{ CustomerDto(customer.id!!, customer.customerNbr, customer.customerName) },
        serviceProvider = serviceProvider?.let{ ServiceProviderDto(serviceProvider.id!!, serviceProvider.providerNbr, serviceProvider.providerName) },
        site = site?.toSiteDto(),
        scanLatitude = scanLatitude,
        scanLongitude = scanLongitude,
        services = entitlements.map { it.toServiceDto() },
        contracts = contracts.map{ ContractDto(it.id!!, it.contractNbr, null) },
        ledgerId = ledgerId,
        actionRequired = actionRequired,
        locationMismatched = locationMismatched,
        missingAttributes = missingAttributes?.split(","),
        serviceMismatched = serviceMismatched,
        mismatchedContractNos = mismatchedServiceContracts?.split(",")
    )
}
