package com.r3.ncr.api.client.dto

import com.r3.ncr.api.dto.*
import com.r3.ncr.api.model.Asset
import com.r3.ncr.api.model.ServiceTagUpdates
import com.r3.ncr.api.model.enum.RecommendedEntitlementAction
import com.r3.ncr.api.model.enum.ServiceStatus
import com.r3.ncr.cordapp.states.asset.AssetData
import com.r3.ncr.cordapp.states.asset.AssetState
import java.time.LocalDate

fun Asset.toAssetData(
    isServiceUpdate: Boolean = true,
    isContractUpdate: Boolean = true,
    srRef: String? = null,
    serviceTagUpdateReqId: String? = null,
    nullifySrRef: Boolean = false,
    nullifyServiceTagUpdateRequestId: Boolean = false,
    appendSrRef: Boolean = false,
    locationHistoryUpdate: Boolean = false
): AssetData =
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
        suggestedServicesToAdd = suggestedServicesToAdd ?: emptyList(),
        suggestedServicesToRemove =suggestedServicesToRemove ?: emptyList(),
        evolvedBy = updatedBy,
        srRef = srRef,
        appendSrRef = appendSrRef,
        suggestedSite = suggestedSite?.ncrSiteId,
        serviceTag = serviceTag,
        serviceTagUpdateRequestId = serviceTagUpdateReqId,
        nullifySrRef = nullifySrRef,
        locationHistoryUpdate = locationHistoryUpdate,
        nullifyServiceTagUpdateRequestId = nullifyServiceTagUpdateRequestId
    )

fun AssetState.toAssetHistoryDto(
    historyStateId: String? = null, siteDto: SiteDto? = null, previousSite: SiteDto? = null, scanInfo: List<ScanInfo>? = null
): AssetHistoryDto =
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
        otherUpdated = otherUpdated,
        scanInfo = scanInfo
    )

data class AssetDataWrapper(
    val asset: Asset,
    val isServiceUpdate: Boolean,
    val isContractUpdate: Boolean,
    val isEndDateExpired: Boolean = false,
    val serviceTagUpdateRequestId: String? = null,
    val nullifySrRef: Boolean = false,
    val nullifyServiceTagUpdateRequestId: Boolean = false
)

data class ScanInfo(
    val srNumber: String?,
    val taskNumber: String?,
    val scanLatitude: String?,
    val scanLongitude: String?,
    val lastScannedTimeStamp: LocalDate?
)