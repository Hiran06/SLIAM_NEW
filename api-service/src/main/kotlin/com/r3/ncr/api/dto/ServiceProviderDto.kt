package com.r3.ncr.api.dto

import com.fasterxml.jackson.annotation.JsonInclude
import com.r3.ncr.api.model.ServiceProvider
import java.time.LocalDateTime
import java.util.*

@JsonInclude(JsonInclude.Include.NON_NULL)
data class ServiceProviderDto (

    val id: String? = null,
    val providerNbr: String? = null,
    val providerName: String? = null,
    val primaryEmail: String? = null,
    val primaryPhone: String? = null,
    val addressLine1: String? = null,
    val addressLine2: String? = null,
    val state: String? = null,
    val city: String? = null,
    val province: String? = null,
    val postalCode: String? = null,
    val county: String? = null,
    val country: String? = null,
    val createdBy: String? = "0",
    val createdAt: LocalDateTime? = null,
    val updatedAt: LocalDateTime? = null,
    val active: Boolean? = true,
    val assetCount: Int? = 0

)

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

