package com.r3.ncr.api.dto

import com.fasterxml.jackson.annotation.JsonInclude
import com.r3.ncr.api.model.Asset
import java.time.LocalDateTime
@JsonInclude(JsonInclude.Include.NON_NULL)
data class AssetDto(

    val id: String? = null,
    val assetType: String,
    val itemInstance: String,
    val manufacturer: String,
    val productId: String,
    val serialNbr: String,
    val softwareKeyId: String?,
    val owner: String?,
    val geotag: String?,
    val isRetired: Boolean,
    val contractId: String?,
    val status: String,
    val createdBy: String = "0",
    val updatedBy: String = "0",
    val createdAt: LocalDateTime?,
    val updatedAt: LocalDateTime?,
    val isactive: Boolean = true

)

fun AssetDto.toModel(createdBy: String) = Asset(
    id = id,
    assetType = assetType,
    itemInstance = itemInstance,
    manufacturer = manufacturer,
    productId = productId,
    serialNbr = serialNbr,
    softwareKeyId = softwareKeyId,
    owner = owner,
    geotag = geotag,
    isRetired = isRetired,
    contractId = contractId,
    status = status,
    createdBy = createdBy,
    updatedBy = createdBy,
    createdAt = createdAt ?: LocalDateTime.now(),
    updatedAt = updatedAt ?: LocalDateTime.now(),
    isactive = isactive?: true,
    isdeleted = false
)


fun Asset.toAssetDto() : AssetDto = AssetDto(
    id = id,
    assetType = assetType,
    itemInstance = itemInstance,
    manufacturer = manufacturer,
    productId = productId,
    serialNbr = serialNbr,
    softwareKeyId = softwareKeyId,
    owner = owner,
    geotag = geotag,
    isRetired = isRetired,
    contractId = contractId,
    status = status,
    createdBy = createdBy,
    updatedBy = createdBy,
    createdAt = createdAt,
    updatedAt = updatedAt,
    isactive = isactive
)