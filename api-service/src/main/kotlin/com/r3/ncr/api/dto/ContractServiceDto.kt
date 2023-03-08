package com.r3.ncr.api.dto

import com.fasterxml.jackson.annotation.JsonInclude
import com.r3.ncr.api.model.Asset
import com.r3.ncr.api.model.Contract
import com.r3.ncr.api.model.Service
import com.r3.ncr.api.model.enum.ServiceCategory
import java.time.LocalDateTime

@JsonInclude(JsonInclude.Include.NON_NULL)
data class ContractServiceDto(

    val id: String? = null,
    val serviceNbr: String?,
    val serviceCategory: ServiceCategory,
    val serviceDesc: String,
    val createdBy: String = "0",
    val updatedBy: String = "0",
    val createdAt: LocalDateTime?,
    val updatedAt: LocalDateTime?,
    val active: Boolean = true,
    val contract: ContractDto?,
    val asset: AssetDto?
) {
    constructor(serviceNbr: String, contractId: String, assetId: String) : this(
        "",
        serviceNbr,
        ServiceCategory.atm_installation,
        "",
        "0",
        "0",
        LocalDateTime.now(),
        LocalDateTime.now(),
        true,
        ContractDto(contractId),
        AssetDto(assetId)
    )
}

fun ContractServiceDto.toModel(createdBy: String) = Service(
    id = id,
    serviceNbr = serviceNbr!!,
    serviceCategory = ServiceCategory.atm_installation,
    serviceDesc = serviceDesc,
    contract = Contract(id = contract?.id),
    asset = Asset(id = asset?.id),
    createdBy = createdBy,
    updatedBy = createdBy,
    createdAt = createdAt ?: LocalDateTime.now(),
    updatedAt = updatedAt ?: LocalDateTime.now(),
    isactive = active ?: true,
    isdeleted = false
)

fun Service.toContractServiceDto(): ContractServiceDto = ContractServiceDto(
    id = id,
    serviceNbr = serviceNbr,
    serviceCategory = serviceCategory!!,
    serviceDesc = serviceDesc,
    createdBy = createdBy,
    updatedBy = createdBy,
    createdAt = createdAt,
    updatedAt = updatedAt,
    active = isactive,
    contract = ContractDto(contract?.id),
    asset = AssetDto(asset?.id)
)