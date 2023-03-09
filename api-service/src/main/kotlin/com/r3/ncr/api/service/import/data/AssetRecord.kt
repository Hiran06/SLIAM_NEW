package com.r3.ncr.api.service.import.data

import com.r3.ncr.api.model.Asset
import com.r3.ncr.api.model.Contract
import com.r3.ncr.api.model.Customer
import com.r3.ncr.api.model.Site
import com.r3.ncr.api.model.enum.AssetStatus
import com.r3.ncr.api.model.enum.AssetType
import java.time.LocalDateTime

data class AssetRecord(

    val assetType: AssetType? = AssetType.ATM,
    val itemInstance: String?,
    val manufacturer: String?,
    val productId: String,
    val serialNbr: String,
    val softwareKeyId: String?,
    val owner: String?,
    val geotag: String?,
    val retired: Boolean = false,
    val status: AssetStatus,
    val atDestination: Boolean = false,
    val customerNbr: String?,
    val ncrSiteId: String?,
    val contractNbr: String? = null,
    val services: Array<String>? = null
)

fun AssetRecord.toModel(modifiedBy: String, assetRecord: AssetRecord, customer: Customer?, site: Site?, contract: Contract?) = Asset(
    "",
    assetType = assetType,
    itemInstance = itemInstance!!,
    manufacturer = manufacturer!!,
    productId = productId,
    serialNbr = serialNbr,
    softwareKeyId = softwareKeyId,
    owner = owner,
    geotag = geotag,
    isretired = retired,
    status = status,
    atDestination = atDestination,
    createdBy = modifiedBy,
    updatedBy = modifiedBy,
    createdAt = LocalDateTime.now(),
    updatedAt = LocalDateTime.now(),
    isactive = true,
    isdeleted = false,
    contract = contract,
    customer = customer,
    site = site
)

fun Asset.toUpdatedModel(modifiedBy: String, assetRecord: AssetRecord, customer: Customer?, site: Site?, contract: Contract?) = Asset(
    id = id,
    assetType = assetRecord.assetType,
    itemInstance = assetRecord.itemInstance!!,
    manufacturer = assetRecord.manufacturer!!,
    productId = assetRecord.productId,
    serialNbr = assetRecord.serialNbr,
    softwareKeyId = assetRecord.softwareKeyId,
    owner = assetRecord.owner,
    geotag = assetRecord.geotag,
    isretired = assetRecord.retired,
    status = assetRecord.status!!,
    atDestination = assetRecord.atDestination,
    createdBy = createdBy,
    updatedBy = modifiedBy,
    createdAt = createdAt,
    updatedAt = LocalDateTime.now(),
    customer = customer,
    contract = contract,
    site = site
)