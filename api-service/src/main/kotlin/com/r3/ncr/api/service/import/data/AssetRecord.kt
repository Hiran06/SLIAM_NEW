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
    val retired: Boolean = false,
    val customerNbr: String?,
    val ncrSiteId: String?,
    val atDestination: Boolean = false,
    val services: Array<String>? = null

)

fun AssetRecord.toModel(id: String, modifiedBy: String, status: AssetStatus, customer: Customer?, site: Site?) = Asset(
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
    site = site,
    contracts = null,
    services = null
)

fun Asset.toUpdatedModel(modifiedBy: String, status: AssetStatus, assetRecord: AssetRecord, customer: Customer?, site: Site?) = Asset(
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
    site = site,
    contracts = null,
    services = null
)