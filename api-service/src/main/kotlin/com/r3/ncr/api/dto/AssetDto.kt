package com.r3.ncr.api.dto

import com.fasterxml.jackson.annotation.JsonInclude
import com.r3.ncr.api.model.Asset
import java.time.LocalDateTime
@JsonInclude(JsonInclude.Include.NON_NULL)
data class AssetDto(

    val id: String? = null,
    val assetType: String? = "ATM",
    val itemInstance: String = "Default",
    val manufacturer: String,
    val productId: String,
    val serialNbr: String,
    val softwareKeyId: String?,
    val owner: String?,
    val address: Address?,
    val geotag: String?,
    val retired: Boolean,
    val contract: String?,
    val status: String,
    val createdBy: String = "0",
    val updatedBy: String = "0",
    val createdAt: LocalDateTime?,
    val updatedAt: LocalDateTime?,
    val active: Boolean = true

){
    constructor(itemInstance: String, productId: String, serialNbr: String, softwareKeyId: String?) : this("", "", itemInstance, "", productId, serialNbr, softwareKeyId, "", null,"", false, "", "", "0", "0", LocalDateTime.now(), LocalDateTime.now())
}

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
    isretired = retired,
    contract = contract,
    status = status,
    createdBy = createdBy,
    updatedBy = createdBy,
    createdAt = createdAt ?: LocalDateTime.now(),
    updatedAt = updatedAt ?: LocalDateTime.now(),
    isactive = active?: true,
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
    address = Address("","", "","","","",""),
    geotag = geotag,
    retired = isretired,
    contract = contract,
    status = status,
    createdBy = createdBy,
    updatedBy = createdBy,
    createdAt = createdAt,
    updatedAt = updatedAt,
    active = isactive
)