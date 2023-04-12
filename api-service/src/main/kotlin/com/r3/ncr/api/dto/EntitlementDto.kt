package com.r3.ncr.api.dto

import com.fasterxml.jackson.annotation.JsonInclude
import com.r3.ncr.api.model.Entitlement
import com.r3.ncr.cordapp.states.ServiceCategory
import java.time.LocalDateTime

@JsonInclude(JsonInclude.Include.NON_NULL)
data class EntitlementDto(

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

fun EntitlementDto.toModel(createdBy: String) = toModel(createdBy, null, null)

fun EntitlementDto.toModelAssetService(createdBy: String, assetId: String) = toModel(createdBy, assetId, null)

fun EntitlementDto.toModelContractService(createdBy: String, contractId: String) = toModel(createdBy, null, contractId)

fun EntitlementDto.toModel(createdBy: String, assetId: String?, contractId: String?) = Entitlement(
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

fun Entitlement.toServiceDto(): EntitlementDto = EntitlementDto (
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