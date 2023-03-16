package com.r3.ncr.api.dto

import com.fasterxml.jackson.annotation.JsonInclude
import com.r3.ncr.api.model.*
import com.r3.ncr.api.model.enum.AssetStatus
import com.r3.ncr.api.model.enum.AssetType
import java.time.LocalDateTime

@JsonInclude(JsonInclude.Include.NON_NULL)
data class AssetDto(

    val id: String? = null,
    val assetType: AssetType? = AssetType.ATM,
    val itemInstance: String?,
    val manufacturer: String?,
    val productId: String?,
    val serialNbr: String?,
    val softwareKeyId: String?,
    val owner: String?,
    val retired: Boolean?,
    val status: AssetStatus?,
    val atDestination: Boolean? = false,
    val createdBy: String?,
    val updatedBy: String?,
    val createdAt: LocalDateTime?,
    val updatedAt: LocalDateTime?,
    val active: Boolean? = true,
    val customer: CustomerDto?,
    val site: SiteDto?,
    val contracts: List<ContractDto>? = null,
    val services: List<ServiceDto>? = null

) {
    constructor(id: String?, itemInstance: String?, productId: String?, serialNbr: String?, softwareKeyId: String?) : this(
        id,
        AssetType.ATM,
        itemInstance,
        "",
        productId,
        serialNbr,
        softwareKeyId,
        "",
        false,
        null,
        false,
        "0",
        "0",
        LocalDateTime.now(),
        LocalDateTime.now(),
        true,
        null,
        null,
        null,
        null
    )

    constructor(id: String?, itemInstance: String?, productId: String?, serialNbr: String?) : this(id, itemInstance, productId, serialNbr, "")

    constructor(id: String?) : this(id, null, null, null, null)
}

fun AssetDto.toModel(createdBy: String) = Asset(
    id = id,
    assetType = assetType,
    itemInstance = itemInstance!!,
    manufacturer = manufacturer!!,
    productId = productId!!,
    serialNbr = serialNbr!!,
    softwareKeyId = softwareKeyId,
    owner = owner,
    isretired = retired!!,
    status = status!!,
    atDestination = atDestination,
    createdBy = createdBy,
    updatedBy = createdBy,
    createdAt = createdAt ?: LocalDateTime.now(),
    updatedAt = updatedAt ?: LocalDateTime.now(),
    isactive = active!!,
    isdeleted = false,
    customer = customer?.let{Customer(id = customer.id)},
    site = if(site?.id != null) { Site(id = site.id) } else { site?.toModel(createdBy) },
    contracts = null,
    services = null
)

fun Asset.toAssetDto(): AssetDto {
    return AssetDto(
        id = id,
        assetType = assetType,
        itemInstance = itemInstance,
        manufacturer = manufacturer,
        productId = productId,
        serialNbr = serialNbr,
        softwareKeyId = softwareKeyId,
        owner = owner,
        retired = isretired,
        status = status,
        atDestination = atDestination,
        createdBy = createdBy,
        updatedBy = createdBy,
        createdAt = createdAt,
        updatedAt = updatedAt,
        active = isactive,
        customer = customer?.let{ CustomerDto(customer.id!!, customer.customerNbr, customer.customerName) },
        site = site?.toSiteDto(),
        services = services?.map { it.toServiceDto() },
        contracts = contracts?.map{ ContractDto(it.contract?.id!!, it.contract.contractNbr) }
    )
}