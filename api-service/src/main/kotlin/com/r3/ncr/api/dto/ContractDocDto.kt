package com.r3.ncr.api.dto

import com.fasterxml.jackson.annotation.JsonInclude
import com.r3.ncr.api.model.ContractDoc
import java.time.LocalDateTime
@JsonInclude(JsonInclude.Include.NON_NULL)
data class ContractDocDto(

    val id: String? = null,
    val docName: String,
    val docLocation: String,
    val contract: String,
    val createdBy: String?,
    val updatedBy: String?,
    val createdAt: LocalDateTime?,
    val updatedAt: LocalDateTime?,
    val isactive: Boolean = true

)

fun ContractDocDto.toModel(createdBy: String) = ContractDoc (
    id = id,
    docName = docName,
    docLocation = docLocation,
    contract = contract,
    createdBy = createdBy,
    updatedBy = createdBy,
    createdAt = createdAt ?: LocalDateTime.now(),
    updatedAt = updatedAt ?: LocalDateTime.now(),
    isactive = isactive?: true,
    isdeleted = false
)


fun ContractDoc.toContractDocDto() : ContractDocDto = ContractDocDto(
    id = id,
    docName = docName,
    docLocation = docLocation,
    contract = contract,
    createdBy = createdBy,
    updatedBy = createdBy,
    createdAt = createdAt,
    updatedAt = updatedAt,
    isactive = isactive
)