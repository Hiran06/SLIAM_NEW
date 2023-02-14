package com.r3.ncr.api.dto

import com.fasterxml.jackson.annotation.JsonInclude
import com.r3.ncr.api.model.Contractservice
import java.time.LocalDateTime
@JsonInclude(JsonInclude.Include.NON_NULL)
data class ContractserviceDto(

    val id: String? = null,
    val serviceNbr: String,
    val serviceCategory: String,
    val serviceDesc: String,
    val contractId: String?,
    val siteId: String?,
    val createdBy: String = "0",
    val updatedBy: String = "0",
    val createdAt: LocalDateTime?,
    val updatedAt: LocalDateTime?,
    val isactive: Boolean = true

){
    constructor(serviceNbr: String, contractId: String, siteId: String): this("", serviceNbr, "", "", contractId, siteId, "0", "0", LocalDateTime.now(), LocalDateTime.now(), true)
}

fun ContractserviceDto.toModel(createdBy: String) = Contractservice(
    id = id,
    serviceNbr = serviceNbr,
    serviceCategory = serviceCategory,
    serviceDesc = serviceDesc,
    contract = contractId,
    site = siteId,
    createdBy = createdBy,
    updatedBy = createdBy,
    createdAt = createdAt ?: LocalDateTime.now(),
    updatedAt = updatedAt ?: LocalDateTime.now(),
    isactive = isactive?: true,
    isdeleted = false
)


fun Contractservice.toContractserviceDto(): ContractserviceDto = ContractserviceDto(
    id = id,
    serviceNbr = serviceNbr,
    serviceCategory = serviceCategory,
    serviceDesc = serviceDesc,
    contractId = contract,
    siteId = site,
    createdBy = createdBy,
    updatedBy = createdBy,
    createdAt = createdAt,
    updatedAt = updatedAt,
    isactive = isactive
)