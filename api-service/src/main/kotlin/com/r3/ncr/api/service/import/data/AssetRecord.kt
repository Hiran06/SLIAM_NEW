package com.r3.ncr.api.service.import.data

import com.r3.ncr.api.extensions.toAssetClass
import com.r3.ncr.api.extensions.toLocalDateTime
import com.r3.ncr.api.model.Asset
import com.r3.ncr.api.model.Customer
import com.r3.ncr.api.model.Entitlement
import com.r3.ncr.api.model.Site
import com.r3.ncr.api.model.enum.AssetType
import com.r3.ncr.cordapp.states.asset.AssetStatus
import com.r3.ncr.cordapp.states.asset.IBStatus
import java.time.LocalDateTime

data class AssetRecord(
    val assetType: AssetType? = AssetType.ATM,
    val itemInstanceNbr: String? = null,
    val manufacturer: String? = null,
    val productId: String? = null,
    val serialNbr: String? = null,
    val externalRefNbr: String? = null,
    val assetDescription: String? = null,
    val country: String? = null,
    val softwareKeyId: String? = null,
    val owner: String? = null,
    val retired: Boolean = false,
    val customerNbr: String? = null,
    val serviceProviderNbr: String? = null,
    val siteNbr: String? = null,
    val serviceTag: String? = null,
    val ibStatus: IBStatus = IBStatus.OTHER,
    val previousCustomerNbr: String? = null,
    val previousSiteNbr: String? = null,
    val installedAtAddress: String? = null,
    val installedTs: String? = null,
    val atDestination: Boolean = false,
    val services: List<String> = emptyList(),
    val scanLatitude: String? = null,
    val scanLongitude: String? = null,
    val scanTimeStamp: String? = null
)

fun AssetRecord.toModel(
    modifiedBy: String,
    status: AssetStatus,
    customer: Customer?,
    site: Site?,
    entitlements: MutableSet<Entitlement>? = null,
    fileId: String
) = Asset(
    assetType = assetType,
    itemInstance = itemInstanceNbr!!,
    manufacturer = manufacturer,
    productId = productId!!,
    serialNbr = serialNbr,
    assetClass = productId.toAssetClass(),
    externalRefNbr = externalRefNbr,
    assetDescription = assetDescription,
    country = country,
    softwareKeyId = softwareKeyId,
    isretired = retired,
    status = status,
    ibStatus = ibStatus,
    atDestination = atDestination,
    createdBy = modifiedBy,
    updatedBy = modifiedBy,
    createdAt = LocalDateTime.now(),
    updatedAt = LocalDateTime.now(),
    isactive = true,
    isdeleted = false,
    customer = customer,
    site = site,
    serviceTag = serviceTag,
    installedAddress = installedAtAddress,
    installedTs = if(!installedTs.isNullOrBlank()) installedTs.toLocalDateTime() else null,
    previousCustomerNbr = previousCustomerNbr,
    previousSiteNbr = previousSiteNbr,
    //entitlements = entitlements ?: mutableSetOf(),
    fileId = fileId,
    scanLatitude = scanLatitude,
    scanLongitude = scanLongitude
)

fun Asset.toUpdatedModel(
    modifiedBy: String,
    status: AssetStatus,
    assetRecord: AssetRecord,
    updatedCustomer: Customer?,
    updatedSite: Site?,
    fileId: String,
    autoMoved: Boolean
): Asset {
    return this.copy(
        country = assetRecord.country,
        customer = updatedCustomer,
        site = updatedSite,
        installedTs = if(!assetRecord.installedTs.isNullOrBlank()) assetRecord.installedTs.toLocalDateTime() else null,
        externalRefNbr = assetRecord.externalRefNbr,
        serviceTag = assetRecord.serviceTag,
        previousCustomerNbr = assetRecord.previousCustomerNbr,
        previousSiteNbr = assetRecord.previousSiteNbr,
        updatedAt = LocalDateTime.now(),
        updatedBy = modifiedBy,
        status = status,
        ibStatus = assetRecord.ibStatus,
        fileId = fileId,
        autoMoved = autoMoved
    )
}