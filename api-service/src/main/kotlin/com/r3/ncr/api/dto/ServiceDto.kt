package com.r3.ncr.api.dto

import com.fasterxml.jackson.annotation.JsonInclude
import com.r3.ncr.api.model.Asset
import com.r3.ncr.api.model.Contract
import com.r3.ncr.api.model.Service
import com.r3.ncr.api.model.enum.ServiceCategory
import java.time.LocalDateTime

@JsonInclude(JsonInclude.Include.NON_NULL)
data class ServiceDto(

    val id: String? = null,
    val serviceNbr: String?,
    val serviceCategory: ServiceCategory?,
    val serviceDesc: String?,
    val createdBy: String = "0",
    val updatedBy: String = "0",
    val createdAt: LocalDateTime?,
    val updatedAt: LocalDateTime?,
    val active: Boolean = true,
    val assetId: String?,
    val contractId: String?

) {
    constructor(serviceCategory: ServiceCategory, contractId: String?, assetId: String?) : this(
        "",
        "",
        serviceCategory,
        serviceCategory.description,
        "0",
        "0",
        LocalDateTime.now(),
        LocalDateTime.now(),
        true,
        assetId,
        contractId
    )

    constructor(serviceCategory: ServiceCategory) : this(serviceCategory, null, null)
}

fun ServiceDto.toModel(createdBy: String) = toModel(createdBy, null, null)

fun ServiceDto.toModelAssetService(createdBy: String, assetId: String) = toModel(createdBy, assetId, null)

fun ServiceDto.toModelContractService(createdBy: String, contractId: String) = toModel(createdBy, null, contractId)

fun ServiceDto.toModel(createdBy: String, assetId: String?, contractId: String?) = Service(
    id = id,
    serviceNbr = serviceNbr,
    serviceCategory = serviceCategory,
    serviceDesc = serviceCategory?.description,
    createdBy = createdBy,
    updatedBy = createdBy,
    createdAt = createdAt ?: LocalDateTime.now(),
    updatedAt = updatedAt ?: LocalDateTime.now(),
    isactive = active ?: true,
    isdeleted = false,
    assetId = assetId,
    contractId = contractId
)

fun Service.toServiceDto(): ServiceDto = ServiceDto (
    id = id,
    serviceNbr = serviceNbr,
    serviceCategory = serviceCategory,
    serviceDesc = serviceCategory?.description,
    createdBy = createdBy,
    updatedBy = createdBy,
    createdAt = createdAt,
    updatedAt = updatedAt,
    active = isactive,
    assetId = assetId,
    contractId = contractId
)