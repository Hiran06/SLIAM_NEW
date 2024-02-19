package com.r3.ncr.api.dto

import com.fasterxml.jackson.annotation.JsonInclude
import com.r3.ncr.api.model.Entitlement
import com.r3.ncr.api.model.enum.ServiceStatus
import com.r3.ncr.cordapp.states.ServiceCategory
import java.time.LocalDateTime

@JsonInclude(JsonInclude.Include.NON_NULL)
data class EntitlementDto(

    val id: String? = null,
    val serviceNbr: String? = null,
    val serviceCategory: ServiceCategory? = null,
    val serviceStatus: ServiceStatus? = null,
    val autoUpdate: Boolean = false,
    val added: Boolean = false,
    val removed: Boolean = false,
    val serviceDesc: String? = null,
    val createdBy: String?  = null,
    val updatedBy: String?  = null,
    val createdAt: LocalDateTime? = null,
    val updatedAt: LocalDateTime? = null,
    val active: Boolean = true,
    val assetId: String? = null,
    val contractId: String? = null,
    val contractIdentifier: String? = null

)

fun EntitlementDto.toModel(createdBy: String, assetId: String? = null, contractId: String? = null) = Entitlement(
    id = id,
    serviceNbr = serviceNbr,
    serviceCategory = serviceCategory,
    serviceStatus = serviceStatus,
    serviceDesc = serviceCategory?.description,
    createdBy = createdBy,
    updatedBy = createdBy,
    createdAt = createdAt ?: LocalDateTime.now(),
    updatedAt = updatedAt ?: LocalDateTime.now(),
    isactive = active,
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