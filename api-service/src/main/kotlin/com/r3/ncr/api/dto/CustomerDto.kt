package com.r3.ncr.api.dto

import com.fasterxml.jackson.annotation.JsonInclude
import com.r3.ncr.api.model.Customer
import java.time.LocalDateTime
import java.util.*

@JsonInclude(JsonInclude.Include.NON_NULL)
data class CustomerDto(

    val id: String? = null,
    val customerNbr: String? = null,
    val customerName: String? = null,
    val contactPerson: String? = null,
    val primaryEmail: String? = null,
    val primaryPhone: String? = null,
    val hqAddressline1: String? = null,
    val hqAddressline2: String? = null,
    val hqState: String? = null,
    val hqCity: String? = null,
    val hqProvince: String? = null,
    val hqPostalcode: String? = null,
    val hqCounty: String? = null,
    val hqCountry: String? = null,
    val createdBy: String? = "0",
    val createdAt: LocalDateTime? = null,
    val updatedAt: LocalDateTime? = null,
    val active: Boolean? = true,
    val assetCount: Int = -1,
    val contractCount: Int = -1,
    val siteCount: Int = -1,
    val autoMovedAssetCount: Int = -1,
    val actionRequiredAssetCount: Int = -1,
    val serviceMismatchAssetCount: Int = -1

)

fun CustomerDto.toModel(createdBy: String) = Customer(
    id = id,
    customerNbr = customerNbr!!,
    customerName = customerName!!,
    contactPerson = contactPerson,
    primaryEmail = primaryEmail,
    primaryPhone = primaryPhone,
    hqAddressline1 = hqAddressline1,
    hqAddressline2 = hqAddressline2,
    hqState = hqState,
    hqCity = hqCity,
    hqProvince = hqProvince,
    hqPostalcode = hqPostalcode,
    hqCounty = hqCounty,
    hqCountry = hqCountry,
    createdBy = createdBy,
    updatedBy = createdBy,
    createdAt = createdAt ?: LocalDateTime.now(),
    updatedAt = updatedAt ?: LocalDateTime.now(),
    isactive = active ?: true,
    isdeleted = false
)

fun Customer.toCustomerDto(assetCount: Int = 0,
                           siteCount: Int = 0,
                           contractCount: Int = 0,
                           autoMovedAssetCount: Int = 0,
                           actionRequiredAssetCount: Int = 0,
                           serviceMismatchAssetCount: Int = 0
): CustomerDto = CustomerDto(
    id = id,
    customerNbr = customerNbr,
    customerName = customerName,
    contactPerson = contactPerson,
    primaryEmail = primaryEmail,
    primaryPhone = primaryPhone,
    hqAddressline1 = hqAddressline1,
    hqAddressline2 = hqAddressline2,
    hqState = hqState,
    hqCity = hqCity,
    hqProvince = hqProvince,
    hqPostalcode = hqPostalcode,
    hqCounty = hqCounty,
    hqCountry = hqCountry,
    createdAt = createdAt,
    createdBy = createdBy,
    updatedAt = updatedAt,
    active = isactive,
    assetCount = assetCount,
    contractCount = contractCount,
    siteCount = siteCount,
    autoMovedAssetCount = autoMovedAssetCount,
    actionRequiredAssetCount = actionRequiredAssetCount,
    serviceMismatchAssetCount = serviceMismatchAssetCount
)

