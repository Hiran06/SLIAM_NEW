package com.r3.ncr.api.dto

import com.fasterxml.jackson.annotation.JsonInclude
import com.fasterxml.jackson.annotation.JsonInclude.Include
import com.r3.ncr.api.model.*
import com.r3.ncr.api.model.enum.AssetType
import com.r3.ncr.cordapp.states.asset.AssetProposalStatus
import com.r3.ncr.cordapp.states.asset.AssetStatus
import com.r3.ncr.cordapp.states.asset.AssetServiceStatus
import java.time.LocalDate
import java.time.LocalDateTime

@JsonInclude(Include.NON_NULL)
data class AssetDto(

    val id: String? = null,
    val assetType: AssetType? = AssetType.ATM,
    val itemInstance: String? = null,
    val manufacturer: String? = null,
    val productId: String? = null,
    val serialNbr: String? = null,
    val assetClass: String? = null,
    val softwareKeyId: String? = null,
    val retired: Boolean = false,
    val status: AssetStatus? = null,
    val assetServiceStatus: AssetServiceStatus? = null,
    val atDestination: Boolean = false,
    val createdBy: String? = null,
    val updatedBy: String? = null,
    val createdAt: LocalDateTime? = null,
    val updatedAt: LocalDateTime? = null,
    val active: Boolean? = null,
    val customer: CustomerDto? = null,
    val serviceProvider: ServiceProviderDto? = null,
    val site: SiteDto? = null,
    val scanLatitude: String? = null,
    val scanLongitude: String? = null,
    @JsonInclude(Include.NON_EMPTY)
    val contracts: List<ContractDto> = emptyList(),
    @JsonInclude(Include.NON_EMPTY)
    val services: List<EntitlementDto> = emptyList(),
    @JsonInclude(Include.NON_EMPTY)
    val addedServices: List<String> = emptyList(),
    @JsonInclude(Include.NON_EMPTY)
    val removedServices: List<String> = emptyList(),
    val ledgerId: String? = null,
    val installedAddress: String? = null,
    val installedTs: LocalDateTime? = null,
    val lastScannedTimeStamp: LocalDate? = null,
    val previousCustomerNbr: String? = null,
    val previousSiteNbr: String? = null,

    val locationUpdated: Boolean = false,
    val contractUpdated: Boolean = false,
    val serviceUpdated: Boolean = false,
    val ownerUpdated: Boolean = false,

    val actionRequired: Boolean = false,
    val locationMismatched: Boolean = false,
    val serviceMismatched: Boolean = false,
    val autoMoved: Boolean = false,
    val autoUpdated: Boolean = false,
    val newLocationScan: Boolean = false,
    val mismatchedContractNos: List<String>? = null,
    val missingAttributes: List<String>? = null,

    val proposalId: String? = null,
    val proposalStatus: AssetProposalStatus? = null,
    val proposalRejectionReason: String? = null,
    val endDate: LocalDate? = null,

    val terminationDate: LocalDate? = null,
    val serviceTag: String? = null,
    val assetDescription: String? = null,
    val externalRefNbr: String? = null,
    val updateFrozen: Boolean = false,
    val requireContract: Boolean = false
)

fun AssetDto.toModel(createdBy: String) = Asset(
    id = id,
    assetType = assetType,
    itemInstance = itemInstance!!,
    manufacturer = manufacturer,
    productId = productId!!,
    serialNbr = serialNbr!!,
    assetClass = productId.split("-")[0],
    softwareKeyId = softwareKeyId,
    isretired = retired,
    status = status,
    atDestination = atDestination ?: false,
    createdBy = createdBy,
    updatedBy = createdBy,
    createdAt = createdAt ?: LocalDateTime.now(),
    updatedAt = updatedAt ?: LocalDateTime.now(),
    isactive = active!!,
    isdeleted = false,
    scanLatitude = scanLatitude,
    scanLongitude = scanLongitude,
    customer = customer?.id?.let { Customer(id = customer.id) },
    serviceProvider = serviceProvider?.id?.let { ServiceProvider(id = serviceProvider.id) },
    site = if (site?.id != null && customer?.id != null) {
        Site(id = site.id)
    } else {
        site?.toModel(createdBy, customer?.id!!)
    },
    entitlements = services.map { Entitlement(id = it.id, serviceNbr = it.serviceNbr, assetId = id) }.toMutableSet()
)

fun Asset.toAssetDto(assetServiceStatus: AssetServiceStatus? = null): AssetDto {
    return AssetDto(
        id = id,
        assetType = assetType,
        itemInstance = itemInstance,
        manufacturer = manufacturer,
        productId = productId,
        serialNbr = serialNbr,
        assetClass = assetClass,
        softwareKeyId = softwareKeyId,
        retired = isretired,
        status = status,
        assetServiceStatus = assetServiceStatus,
        atDestination = atDestination,
        createdBy = createdBy,
        updatedBy = createdBy,
        createdAt = createdAt,
        updatedAt = updatedAt,
        active = isactive,
        customer = customer?.let {
            CustomerDto(
                id = customer.id!!,
                customerNbr = customer.customerNbr,
                customerName = customer.customerName
            )
        },
        serviceProvider = serviceProvider?.let {
            ServiceProviderDto(
                id = serviceProvider.id!!,
                providerNbr = serviceProvider.providerNbr,
                providerName = serviceProvider.providerName
            )
        },
        site = site?.let {
            SiteDto(
                id = site.id,
                name = site.name,
                ncrSiteId = site.ncrSiteId,
                siteStatus = site.siteStatus,
                geotag = if (site.latitude != null && site.longitude != null) listOf(
                    site.latitude,
                    site.longitude
                ) else null
            )
        },
        scanLatitude = scanLatitude,
        scanLongitude = scanLongitude,
        services = entitlements.map { EntitlementDto(serviceNbr = it.serviceNbr) },
        contracts = latestActiveContract?.let {
            listOf(
                ContractDto(
                    id = it.id,
                    contractNbr = it.contractNbr,
                    contractModifier = it.contractModifier
                )
            )
        } ?: emptyList(),
        ledgerId = ledgerId,
        actionRequired = actionRequired,
        locationMismatched = locationMismatched,
        missingAttributes = missingAttributes?.split(","),
        serviceMismatched = serviceMismatched,
        mismatchedContractNos = mismatchedContractNbrs?.split(","),
        autoMoved = autoMoved,
        autoUpdated = autoUpdated,
        contractUpdated = contractUpdated,
        newLocationScan = newLocationScan,
        installedAddress = installedAddress,
        installedTs = installedTs,
        requireContract = requireContract,
        lastScannedTimeStamp = lastScannedTimeStamp,
        updateFrozen = updateFrozen
    )
}
