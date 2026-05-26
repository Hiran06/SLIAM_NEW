package com.r3.ncr.api.dto

import com.fasterxml.jackson.annotation.JsonInclude
import com.r3.ncr.api.model.Contract
import com.r3.ncr.api.model.ContractAssets
import com.r3.ncr.api.model.Customer
import com.r3.ncr.cordapp.states.contract.ContractCategory
import com.r3.ncr.cordapp.states.contract.ContractStatus
import java.time.LocalDate
import java.time.LocalDateTime

@JsonInclude(JsonInclude.Include.NON_NULL)
data class ContractDto(

    val id: String? = null,
    val contractNbr: String? = null,
    val contractModifier: String? = null,
    val category: ContractCategory? = ContractCategory.SERVICE,
    val customer: CustomerDto? = null,
    val ncrId: String? = null,
    val status: ContractStatus? = null,
    val startDate: LocalDate? = null,
    val endDate: LocalDate? = null,
    val currency: String? = null,
    val createdBy: String? = null,
    val updatedBy: String? = null,
    val createdAt: LocalDateTime? = null,
    val updatedAt: LocalDateTime? = null,
    val active: Boolean? = true,
    val autoUpdated: Boolean = false,
    val assetUpdated: Boolean = false,
    val serviceUpdated: Boolean = false,
    val assets: List<AssetDto> = emptyList(),
    val services: List<EntitlementDto> = emptyList(),
    val addedServices: List<String> = emptyList(),
    val removedServices: List<String> = emptyList()

)

fun ContractDto.toModel(updatedBy: String, assets: MutableSet<ContractAssets>) = Contract(
    id = id,
    contractNbr = contractNbr!!,
    contractModifier = contractModifier!!,
    category = category,
    ncrId = ncrId,
    status = status!!,
    startDate = startDate!!,
    endDate = endDate!!,
    currency = currency,
    autoUpdated = autoUpdated,
    createdBy = createdBy ?: updatedBy,
    updatedBy = updatedBy,
    createdAt = createdAt ?: LocalDateTime.now(),
    updatedAt = updatedAt ?: LocalDateTime.now(),
    isactive = active ?: true,
    isdeleted = false,
    customer = if (customer?.id != null) Customer(id = customer.id) else null,
    //assets = assets,
    //entitlements = services.map { Entitlement(id = it.id, serviceNbr = it.serviceNbr, contractId = id, subLineNbr = it.subLineNbr) }.toMutableSet()
)

fun Contract.toContractDto(): ContractDto {
    return ContractDto(
        id = id,
        contractNbr = contractNbr,
        contractModifier = contractModifier,
        category = category,
        customer = if (customer != null) CustomerDto(
            id = customer.id!!,
            customerNbr = customer.customerNbr,
            customerName = customer.customerName
        ) else null,
        ncrId = ncrId,
        status = status,
        startDate = startDate,
        endDate = endDate,
        autoUpdated = autoUpdated,
        createdBy = createdBy,
        updatedBy = createdBy,
        createdAt = createdAt,
        updatedAt = updatedAt,
        active = isactive,
        currency = currency
        //assets = assets.map { AssetDto(id = it.assetId, assetServiceStatus = it.status, endDate = it.endDate) },
        //services = entitlements.map { it.toEntitlementDto() }
    )
}