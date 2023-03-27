package com.r3.ncr.api.dto

import com.fasterxml.jackson.annotation.JsonInclude
import com.r3.ncr.api.model.ServiceProvider
import java.time.LocalDateTime
import java.util.*

@JsonInclude(JsonInclude.Include.NON_NULL)
data class ServiceProviderDto (

    val id: String? = null,
    val providerNbr: String?,
    val providerName: String?,
    val primaryEmail: String?,
    val primaryPhone: String?,
    val addressLine1: String?,
    val addressLine2: String?,
    val state: String?,
    val city: String?,
    val province: String?,
    val postalCode: String?,
    val county: String?,
    val country: String?,
    val createdBy: String? = "0",
    val createdAt: LocalDateTime?,
    val updatedAt: LocalDateTime?,
    val active: Boolean? = true,
    val assetCount: Int? = 0

) {

    constructor(id: String?, providerNbr: String, providerName: String, assetCount: Int? = 0) : this(
        id = id,
        providerNbr = providerNbr,
        providerName = providerName,
        primaryEmail= "",
        primaryPhone = "",
        addressLine1 = "",
        addressLine2 = "",
        state = "",
        city = "",
        province = "",
        postalCode = "",
        county = "",
        country = "",
        createdBy = "",
        createdAt = null,
        updatedAt = null,
        active = null,
        assetCount = assetCount
    )

    constructor(providerNbr: String, providerName: String) : this("", providerNbr, providerName)
    constructor(id: String) : this(id, "","")
}

fun ServiceProviderDto.toModel(createdBy: String) = ServiceProvider(
    id = id,
    providerNbr = providerNbr!!,
    providerName = providerName!!,
    primaryEmail = primaryEmail!!,
    primaryPhone = primaryPhone!!,
    addressLine1 = addressLine1!!,
    addressLine2 = addressLine2!!,
    state = state,
    city = city,
    province = province,
    postalCode = postalCode!!,
    county = county,
    country = country!!,
    createdBy = createdBy,
    updatedBy = createdBy,
    createdAt = createdAt ?: LocalDateTime.now(),
    updatedAt = updatedAt ?: LocalDateTime.now(),
    isactive = active ?: true,
    isdeleted = false
)

fun ServiceProvider.toServiceProviderDto(): ServiceProviderDto = ServiceProviderDto(
    id = id,
    providerNbr = providerNbr,
    providerName = providerName,
    primaryEmail = primaryEmail,
    primaryPhone = primaryPhone,
    addressLine1 = addressLine1,
    addressLine2 = addressLine2,
    state = state,
    city = city,
    province = province,
    postalCode = postalCode,
    county = county,
    country = country,
    createdAt = createdAt,
    createdBy = createdBy,
    updatedAt = updatedAt,
    active = isactive,
    assetCount = assets.size
)

