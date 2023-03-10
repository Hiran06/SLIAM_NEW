package com.r3.ncr.api.dto

import com.fasterxml.jackson.annotation.JsonInclude
import com.r3.ncr.api.model.Asset
import com.r3.ncr.api.model.Contract
import com.r3.ncr.api.model.Customer
import com.r3.ncr.api.model.Service
import com.r3.ncr.api.model.enum.ContractCategory
import com.r3.ncr.api.model.enum.ContractStatus
import java.time.LocalDate
import java.time.LocalDateTime

@JsonInclude(JsonInclude.Include.NON_NULL)
data class ContractDto(

    val id: String? = null,
    val contractNbr: String?,
    val category: ContractCategory? = ContractCategory.service,
    val customer: CustomerDto?,
    val ncrId: String?,
    val status: ContractStatus?,
    val startDate: LocalDate?,
    val endDate: LocalDate?,
    val createdBy: String?,
    val updatedBy: String?,
    val createdAt: LocalDateTime?,
    val updatedAt: LocalDateTime?,
    val active: Boolean? = true,
    val assets: List<AssetDto>?,
    val services: List<ServiceDto>?

) {
    constructor(contractNbr: String, customer: CustomerDto, ncrId: String) : this(
        "",
        contractNbr,
        ContractCategory.service,
        customer,
        ncrId,
        ContractStatus.Pending,
        LocalDate.now(),
        LocalDate.now(),
        "0",
        "0",
        LocalDateTime.now(),
        LocalDateTime.now(),
        true,
        null,
        null
    )

    constructor(id: String?) : this(
        id,
        "",
        ContractCategory.service,
        null,
        "",
        ContractStatus.Pending,
        LocalDate.now(),
        LocalDate.now(),
        "0",
        "0",
        LocalDateTime.now(),
        LocalDateTime.now(),
        true,
        null,
        null
    )

    constructor(id: String, contractNbr: String, customer: CustomerDto?) : this(
        id,
        contractNbr,
        ContractCategory.service,
        customer,
        "",
        ContractStatus.Pending,
        LocalDate.now(),
        LocalDate.now(),
        "0",
        "0",
        LocalDateTime.now(),
        LocalDateTime.now(),
        true,
        null,
        null
    )
}

fun ContractDto.toModel(createdBy: String) = Contract(
    id = id,
    contractNbr = contractNbr!!,
    category = category!!,
    ncrId = ncrId,
    status = status!!,
    startDate = startDate!!,
    endDate = endDate!!,
    createdBy = createdBy,
    updatedBy = createdBy,
    createdAt = createdAt ?: LocalDateTime.now(),
    updatedAt = updatedAt ?: LocalDateTime.now(),
    isactive = active ?: true,
    isdeleted = false,
    customer = if (customer != null) Customer(id = customer.id) else null
)

fun Contract.toContractDto(): ContractDto  = this.toContractDto(null, null)

fun Contract.toContractDto(assets: List<Asset>?, services: List<Service>?): ContractDto {
    return ContractDto(
        id = id,
        contractNbr = contractNbr,
        category = category,
        customer = if (customer != null) CustomerDto(customer.id!!, customer.customerNbr, customer.customerName) else null,
        ncrId = ncrId,
        status = status,
        startDate = startDate,
        endDate = endDate,
        createdBy = createdBy,
        updatedBy = createdBy,
        createdAt = createdAt,
        updatedAt = updatedAt,
        active = isactive,
        assets = assets?.map { it.toAssetDto() },
        services = services?.map { it.toServiceDto() }
    )
}