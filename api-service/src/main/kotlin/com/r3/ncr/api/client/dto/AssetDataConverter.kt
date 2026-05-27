package com.r3.ncr.api.client.dto

import com.r3.ncr.api.dto.*
import com.r3.ncr.api.model.Asset
import com.r3.ncr.api.model.ServiceTagUpdates
import com.r3.ncr.api.model.enum.RecommendedEntitlementAction
import com.r3.ncr.api.model.enum.ServiceStatus
import com.r3.ncr.cordapp.states.asset.AssetData
import com.r3.ncr.cordapp.states.asset.AssetState

fun Asset.toAssetData(isServiceUpdate: Boolean = true, isContractUpdate: Boolean = true, srRef: String? = null, serviceTagUpdateReqId: String? = null): AssetData =
    AssetData(
        itemInstanceNbr = itemInstance!!,
        ibStatus = ibStatus,
        productId = productId!!,
        serialNbr = serialNbr!!,
        assetClass = assetClass,
        softwareKeyId = softwareKeyId,
        siteId = site?.ncrSiteId,
        customerId = customer?.customerNbr,
        country = country,
        previousCustomerNbr = previousCustomerNbr,
        previousSiteNbr = previousSiteNbr,
        atDestination = atDestination,
        retired = isretired,
        autoUpdated = autoUpdated,
        autoMoved = autoMoved,
        isServiceUpdate = isServiceUpdate,
        isContractUpdate = isContractUpdate,
        noAvailableContract = noAvailableContract,
        lastScannedTimeStamp = lastScannedTimeStamp,
        locationVerificationStatus = locationVerificationStatus,
        scanLatitude = scanLatitude,
        scanLongitude = scanLongitude,
        //services = entitlements.filter { it.serviceStatus == ServiceStatus.ACTIVE }.mapNotNull { it.serviceNbr },
        suggestedServicesToAdd = suggestedServicesToAdd ?: emptyList(),
        suggestedServicesToRemove =suggestedServicesToRemove ?: emptyList(),
        evolvedBy = updatedBy,
        srRef = srRef,
        serviceTag = serviceTag,
        serviceTagUpdateRequestId = serviceTagUpdateReqId
    )

fun AssetState.toAssetDto(inactiveSuggestions: List<String> = emptyList()): AssetDto {
    val addedServicesInView = addedServices - inactiveSuggestions
    val removedServicesInView = removedServices - inactiveSuggestions
    return AssetDto(
        id = assetId.toString(),
        itemInstance = itemInstanceNbr,
        manufacturer = null,
        productId = productId,
        serialNbr = serialNbr,
        softwareKeyId = softwareKeyId,
        retired = retired,
        active = true,
        status = status,
        assetServiceStatus = assetServiceStatus,
        endDate = endDate,
        atDestination = atDestination,
        site = siteId?.map { SiteDto(ncrSiteId = siteId) }?.firstOrNull(),
        customer = customerId?.map { CustomerDto(customerNbr = customerId) }?.firstOrNull(),
        services = services.map {
            EntitlementDto(
                serviceNbr = it,
                autoUpdate = autoUpdated,
                added = addedServicesInView.contains(it),
                removed = removedServicesInView.contains(it)
            )
        } + addedServicesInView.map {
            EntitlementDto(
                serviceNbr = it,
                autoUpdate = autoUpdated,
                recommendedAction = RecommendedEntitlementAction.ADD.toString()
            )
        } + removedServicesInView.map {
            EntitlementDto(
                serviceNbr = it,
                autoUpdate = autoUpdated,
                recommendedAction = RecommendedEntitlementAction.REMOVE.toString()
            )
        },
        addedServices = addedServicesInView,
        removedServices = removedServicesInView,
        contracts = contracts.map { ContractDto(contractNbr = it.contractNbr, contractModifier = it.contractModifier) },
        autoMoved = autoMoved,
        autoUpdated = autoUpdated,
        assetClass = assetClass,
        previousCustomerNbr = previousCustomerNbr,
        previousSiteNbr = previousSiteNbr,
        locationUpdated = locationUpdated,
        serviceUpdated = serviceUpdated,
        contractUpdated = contractUpdated,
        ownerUpdated = ownerUpdated,
        updatedAt = updatedAt,
        lastScannedTimeStamp = lastScannedTimeStamp,
        locationVerificationStatus = locationVerificationStatus,
        scanLatitude = scanLatitude,
        scanLongitude = scanLongitude,
        updatedBy = evolvedBy
    )
}

fun AssetState.toAssetHistoryDto(historyStateId: String? = null, siteDto: SiteDto? = null, previousSite: SiteDto? = null): AssetHistoryDto =
    AssetHistoryDto(
        historyStateId = historyStateId,
        assetId = assetId.toString(),
        softwareKeyId = softwareKeyId,
        retired = retired,
        status = status,
        atDestination = atDestination,
        site = siteDto ?: siteId?.let { SiteDto(ncrSiteId = siteId) },
        customer = customerId?.let { CustomerDto(customerNbr = customerId) },
        previousSite = previousSite ?: previousSiteNbr?.let { SiteDto(ncrSiteId = previousSiteNbr) },
        services = services,
        addedServices = addedServices,
        removedServices = removedServices,
        contracts = contracts,
        actionOwner = actionOwner.nameOrNull().toString(),
        updatedAt = updatedAt,
        lastScannedTimeStamp = lastScannedTimeStamp,
        locationVerificationStatus = locationVerificationStatus,
        scanLatitude = scanLatitude,
        scanLongitude = scanLongitude,
        evolvedBy = evolvedBy,
        locationUpdated = locationUpdated,
        contractUpdated = contractUpdated,
        serviceUpdated = serviceUpdated,
        ownerUpdated = ownerUpdated,
        autoUpdated = autoUpdated,
        autoMoved = autoMoved,
        otherUpdated = otherUpdated
    )

data class AssetDataWrapper(
    val asset: Asset,
    val isServiceUpdate: Boolean,
    val isContractUpdate: Boolean,
    val isEndDateExpired: Boolean = false,
    val serviceTagUpdateRequestId: String? = null
)