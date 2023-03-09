package com.r3.ncr.api.dto

import com.fasterxml.jackson.annotation.JsonInclude
import com.r3.ncr.api.model.Contract
import com.r3.ncr.api.model.ContractDoc
import java.time.LocalDateTime

@JsonInclude(JsonInclude.Include.NON_NULL)
data class ContractDocDto(

    val id: String? = null,
    val docFile: String,
    val docLocation: String,
    val contractId: String,
    val createdBy: String?,
    val updatedBy: String?,
    val createdAt: LocalDateTime?,
    val updatedAt: LocalDateTime?,
    val active: Boolean = true

){
    constructor(docFile: String, docLocation: String, contractId: String) : this(
        "",
        docFile,
        docLocation,
        contractId,
        "0",
        "0",
        LocalDateTime.now(),
        LocalDateTime.now(),
        true
    )
}

fun ContractDocDto.toModel(createdBy: String) = ContractDoc(
    id = id,
    docFile = docFile,
    docLocation = docLocation,
    checksum = "",
    contract = Contract(contractId),
    createdBy = createdBy,
    updatedBy = createdBy,
    createdAt = createdAt ?: LocalDateTime.now(),
    updatedAt = updatedAt ?: LocalDateTime.now(),
    isactive = active ?: true,
    isdeleted = false
)

fun ContractDoc.toContractDocDto(): ContractDocDto = ContractDocDto(
    id = id,
    docFile = docFile,
    docLocation = docLocation,
    contractId = contract?.id!!,
    createdBy = createdBy,
    updatedBy = createdBy,
    createdAt = createdAt,
    updatedAt = updatedAt,
    active = isactive
)