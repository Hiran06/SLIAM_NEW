package com.r3.ncr.api.dto

import com.fasterxml.jackson.annotation.JsonInclude
import com.r3.ncr.api.model.Contract
import java.time.LocalDate
import java.time.LocalDateTime
@JsonInclude(JsonInclude.Include.NON_NULL)
data class ContractDto(

    val id: String? = null,
    val contractNbr: String,
    val category: String,
    val customerId: String,
    val ncrId: String,
    val status: String,
    val startDate: LocalDate,
    val endDate: LocalDate,
    val createdBy: String?,
    val updatedBy: String?,
    val createdAt: LocalDateTime?,
    val updatedAt: LocalDateTime?,
    val isactive: Boolean = true

)

fun ContractDto.toModel(createdBy: String) = Contract(
    id = id,
    contractNbr = contractNbr,
    category = category,
    customerId = customerId,
    ncrId = ncrId,
    status = status,
    startDate = startDate,
    endDate = endDate,
    createdBy = createdBy,
    updatedBy = createdBy,
    createdAt = createdAt ?: LocalDateTime.now(),
    updatedAt = updatedAt ?: LocalDateTime.now(),
    isactive = isactive?: true,
    isdeleted = false
)


fun Contract.toContractDto() : ContractDto = ContractDto(
    id = id,
    contractNbr = contractNbr,
    category = category,
    customerId = customerId,
    ncrId = ncrId,
    status = status,
    startDate = startDate,
    endDate = endDate,
    createdBy = createdBy,
    updatedBy = createdBy,
    createdAt = createdAt,
    updatedAt = updatedAt,
    isactive = isactive
)