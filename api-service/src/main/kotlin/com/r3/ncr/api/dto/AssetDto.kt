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

    //TODO:: Below variables till country, need to be removed as those are covered in Site
    val addressLine1: String?,
    val addressLine2: String?,
    val city: String?,
    val state: String?,
    val province: String?,
    val postalCode: String?,
    val country: String?,

    val geotag: String?,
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
    val contract: ContractDto? = null,
    val services: List<ServiceDto>?
) {
    constructor(itemInstance: String, productId: String, serialNbr: String, softwareKeyId: String?) : this(
        "",
        AssetType.ATM,
        itemInstance,
        "",
        productId,
        serialNbr,
        softwareKeyId,
        "",
        "",
        "",
        "",
        "",
        "",
        "",
        "",
        "",
        false,
        AssetStatus.Pending,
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

    constructor(id: String?) : this(
        id,
        AssetType.ATM,
        "",
        "",
        "",
        "",
        "",
        "",
        "",
        "",
        "",
        "",
        "",
        "",
        "",
        "",
        false,
        AssetStatus.Pending,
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
}

fun AssetDto.toModel(createdBy: String) = this.toModel(createdBy, null, null)

fun AssetDto.toModel(createdBy: String, siteId: String?, contractId: String?) = Asset(
    id = id,
    assetType = assetType,
    itemInstance = itemInstance!!,
    manufacturer = manufacturer!!,
    productId = productId!!,
    serialNbr = serialNbr!!,
    softwareKeyId = softwareKeyId,
    owner = owner,
    geotag = geotag,
    isretired = retired!!,
    status = status!!,
    atDestination = atDestination,
    createdBy = createdBy,
    updatedBy = createdBy,
    createdAt = createdAt ?: LocalDateTime.now(),
    updatedAt = updatedAt ?: LocalDateTime.now(),
    isactive = active!!,
    isdeleted = false,
    customer = if (customer != null) Customer(id = customer.id) else null,
    contract = if (contract != null) Contract(id = contract.id ?: contractId) else null,
    site = if (site != null) Site(id = site.id ?: siteId) else null
)

fun Asset.toAssetDto(): AssetDto = this.toAssetDto()

fun Asset.toAssetDto(services: List<Service>?): AssetDto {
    return AssetDto(
        id = id,
        assetType = assetType,
        itemInstance = itemInstance,
        manufacturer = manufacturer,
        productId = productId,
        serialNbr = serialNbr,
        softwareKeyId = softwareKeyId,
        owner = owner,
        addressLine1 = site?.addressLine1,
        addressLine2 = site?.addressLine2,
        city = site?.city,
        state = site?.state,
        province = site?.province,
        postalCode = site?.postalCode,
        country = site?.country,
        geotag = geotag,
        retired = isretired,
        contract = if (contract != null) ContractDto(contract.id!!, contract.contractNbr, null) else null,
        status = status,
        atDestination = atDestination,
        createdBy = createdBy,
        updatedBy = createdBy,
        createdAt = createdAt,
        updatedAt = updatedAt,
        active = isactive,
        customer = if (customer != null) CustomerDto(customer?.id!!, customer.customerNbr, customer.customerName) else null,
        site = site?.toSiteDto(),
        services = services?.map { it.toServiceDto() }
    )
}