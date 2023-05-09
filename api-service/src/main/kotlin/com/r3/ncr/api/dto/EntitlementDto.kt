package com.r3.ncr.api.dto

import com.fasterxml.jackson.annotation.JsonInclude
import com.r3.ncr.api.model.Entitlement
import com.r3.ncr.api.model.enum.ServiceStatus
import com.r3.ncr.cordapp.states.ServiceCategory
import java.time.LocalDateTime

@JsonInclude(JsonInclude.Include.NON_NULL)
data class EntitlementDto(

    val id: String? = null,
    val serviceNbr: String?,
    val serviceCategory: ServiceCategory?,
    val serviceStatus: ServiceStatus?,
    val serviceDesc: String?,
    val createdBy: String = "0",
    val updatedBy: String = "0",
    val createdAt: LocalDateTime?,
    val updatedAt: LocalDateTime?,
    val active: Boolean = true,
    val assetId: String?,
    val contractId: String?

) {
    constructor(serviceNbr: String, contractId: String?, assetId: String?) : this(
        "",
        "",
        ServiceCategory.SERVICE,
        null,
        serviceNbr,
        "0",
        "0",
        LocalDateTime.now(),
        LocalDateTime.now(),
        true,
        assetId,
        contractId
    )

    constructor(serviceNbr: String) : this(serviceNbr, null, null)
}

fun EntitlementDto.toModel(createdBy: String) = toModel(createdBy, null, null)

fun EntitlementDto.toModelAssetEntitlement(createdBy: String, assetId: String) = toModel(createdBy, assetId, null)

fun EntitlementDto.toModelContractEntitlement(createdBy: String, contractId: String) = toModel(createdBy, null, contractId)

fun EntitlementDto.toModel(createdBy: String, assetId: String?, contractId: String?) = Entitlement(
    id = id,
    serviceNbr = serviceNbr,
    serviceCategory = serviceCategory,
    serviceStatus = serviceStatus,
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

fun Entitlement.toEntitlementDto(): EntitlementDto = EntitlementDto (
    id = id,
    serviceNbr = serviceNbr!!,
    serviceCategory = serviceCategory,
    serviceStatus = serviceStatus,
    serviceDesc = serviceDesc,
    createdBy = createdBy,
    updatedBy = createdBy,
    createdAt = createdAt,
    updatedAt = updatedAt,
    active = isactive,
    assetId = assetId,
    contractId = contractId
)