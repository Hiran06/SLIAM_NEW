package com.r3.ncr.api.dto

import com.fasterxml.jackson.annotation.JsonInclude
import com.r3.ncr.api.model.*
import com.r3.ncr.api.model.enum.ContractCategory
import com.r3.ncr.cordapp.states.contract.ContractProposalStatus
import com.r3.ncr.cordapp.states.contract.ContractStatus
import java.time.LocalDate
import java.time.LocalDateTime

@JsonInclude(JsonInclude.Include.NON_NULL)
data class ContractDto(

    val id: String? = null,
    val contractNbr: String?,
    val contractModifier: String?,
    val category: ContractCategory? = ContractCategory.service,
    val customer: CustomerDto?,
    val ncrId: String?,
    val status: ContractStatus? = ContractStatus.PendingApproval,
    val startDate: LocalDate?,
    val endDate: LocalDate?,
    val createdBy: String?,
    val updatedBy: String?,
    val createdAt: LocalDateTime?,
    val updatedAt: LocalDateTime?,
    val active: Boolean? = true,
    val assets: List<AssetDto> = emptyList(),
    val services: List<EntitlementDto> = emptyList(),

    val proposalId: String? = null,
    val proposalRejectionReason: String? = null,
    val proposalStatus: ContractProposalStatus? = null

) {
    constructor(id: String, contractNbr: String?, customerId: String?, ncrId: String? = "", assets: List<AssetDto> = emptyList(), services: List<EntitlementDto> = emptyList()) : this(
        id = id,
        contractNbr = contractNbr,
        contractModifier = null,
        category = ContractCategory.service,
        customer = if(customerId != null) CustomerDto(customerId)  else null ,
        ncrId = ncrId,
        status = null,
        startDate = null,
        endDate = null,
        createdBy = null,
        updatedBy = null,
        createdAt = null,
        updatedAt = null,
        active = null,
        assets = assets,
        services = services
    )

    constructor(id: String) : this(id, "", "", "")
}

fun ContractDto.toModel(createdBy: String, assets: MutableSet<Asset>?) = Contract(
    id = id,
    contractNbr = contractNbr!!,
    contractModifier = contractModifier,
    category = category!!,
    ncrId = ncrId,
    status = status,
    startDate = startDate!!,
    endDate = endDate!!,
    createdBy = createdBy,
    updatedBy = createdBy,
    createdAt = createdAt ?: LocalDateTime.now(),
    updatedAt = updatedAt ?: LocalDateTime.now(),
    isactive = active ?: true,
    isdeleted = false,
    customer = if (customer?.id != null) Customer(id = customer.id) else null,
    assets = assets?: mutableSetOf(),
    entitlements = services.map{Entitlement(it.id, it.serviceNbr, id, null)}.toMutableSet()
)

fun Contract.toContractDto(): ContractDto {
    return ContractDto(
        id = id,
        contractNbr = contractNbr,
        contractModifier = contractModifier,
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
        assets = assets.map {it.toAssetDto()},
        services = entitlements.map { it.toEntitlementDto() }
    )
}