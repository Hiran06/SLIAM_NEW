package com.r3.ncr.api.dto

import com.fasterxml.jackson.annotation.JsonInclude
import com.r3.ncr.api.model.Service
import com.r3.ncr.api.model.enum.ServiceCategory
import java.time.LocalDateTime
@JsonInclude(JsonInclude.Include.NON_NULL)
data class ContractServiceDto(

    val id: String? = null,
    val serviceNbr: String,
    val serviceCategory: ServiceCategory,
    val serviceDesc: String,
    val contractId: String?,
    val siteId: String?,
    val createdBy: String = "0",
    val updatedBy: String = "0",
    val createdAt: LocalDateTime?,
    val updatedAt: LocalDateTime?,
    val active: Boolean = true

){
    constructor(serviceNbr: String, contractId: String, siteId: String): this("", serviceNbr, ServiceCategory.atm_installation, "", contractId, siteId, "0", "0", LocalDateTime.now(), LocalDateTime.now(), true)
}

fun ContractServiceDto.toModel(createdBy: String) = Service(
    id = id,
    serviceNbr = serviceNbr,
    serviceCategory = ServiceCategory.atm_installation,
    serviceDesc = serviceDesc,
    contract = contractId,
    site = null,
    createdBy = createdBy,
    updatedBy = createdBy,
    createdAt = createdAt ?: LocalDateTime.now(),
    updatedAt = updatedAt ?: LocalDateTime.now(),
    isactive = active?: true,
    isdeleted = false
)


fun Service.toContractserviceDto(): ContractServiceDto = ContractServiceDto(
    id = id,
    serviceNbr = serviceNbr,
    serviceCategory = serviceCategory!!,
    serviceDesc = serviceDesc,
    contractId = contract,
    siteId = null,
    createdBy = createdBy,
    updatedBy = createdBy,
    createdAt = createdAt,
    updatedAt = updatedAt,
    active = isactive
)