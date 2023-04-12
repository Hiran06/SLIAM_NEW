package com.r3.ncr.api.service.import.data

import com.r3.ncr.api.model.*
import com.r3.ncr.api.model.enum.AssetType
import com.r3.ncr.cordapp.states.ServiceCategory
import com.r3.ncr.cordapp.states.asset.AssetStatus
import java.time.LocalDateTime

data class AssetRecord(

    val assetType: AssetType? = AssetType.ATM,
    val itemInstance: String?,
    val manufacturer: String?,
    val productId: String,
    val serialNbr: String,
    val softwareKeyId: String?,
    val owner: String?,
    val retired: Boolean = false,
    val customerNbr: String?,
    val serviceProviderNbr: String?,
    val ncrSiteId: String?,
    val atDestination: Boolean = false,
    val services: List<ServiceCategory> = emptyList(),
    val scanLatitude: String?,
    val scanLongitude: String?

)

fun AssetRecord.toModel(id: String, modifiedBy: String, status: AssetStatus, customer: Customer?, serviceProvider: ServiceProvider?, site: Site?, entitlements: MutableSet<Entitlement>?, fileId: String) = Asset(
    id = id,
    assetType = assetType,
    itemInstance = itemInstance!!,
    manufacturer = manufacturer!!,
    productId = productId,
    serialNbr = serialNbr,
    softwareKeyId = softwareKeyId,
    owner = owner,
    isretired = retired,
    status = status,
    atDestination = atDestination,
    createdBy = modifiedBy,
    updatedBy = modifiedBy,
    createdAt = LocalDateTime.now(),
    updatedAt = LocalDateTime.now(),
    isactive = true,
    isdeleted = false,
    customer = customer,
    serviceProvider = serviceProvider,
    site = site,
    entitlements = entitlements?:mutableSetOf(),
    fileId = fileId,
    scanLatitude = scanLatitude,
    scanLongitude = scanLongitude
)

fun Asset.toUpdatedModel(modifiedBy: String, status: AssetStatus, assetRecord: AssetRecord, customer: Customer?, serviceProvider: ServiceProvider?, site: Site?, entitlements: MutableSet<Entitlement>?, fileId: String, scanLatitude: String?, scanLongitude: String?) = Asset(
    id = id,
    assetType = assetRecord.assetType,
    itemInstance = assetRecord.itemInstance!!,
    manufacturer = assetRecord.manufacturer!!,
    productId = assetRecord.productId,
    serialNbr = assetRecord.serialNbr,
    softwareKeyId = assetRecord.softwareKeyId,
    owner = assetRecord.owner,
    isretired = assetRecord.retired,
    status = status,
    atDestination = assetRecord.atDestination,
    createdBy = createdBy,
    updatedBy = modifiedBy,
    createdAt = createdAt,
    updatedAt = LocalDateTime.now(),
    isactive = true,
    isdeleted = false,
    customer = customer,
    serviceProvider = serviceProvider,
    site = site,
    entitlements = entitlements?:mutableSetOf(),
    fileId = fileId,
    scanLatitude = scanLatitude,
    scanLongitude = scanLongitude
)