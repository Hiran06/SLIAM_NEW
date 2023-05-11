package com.r3.ncr.api.dto

import com.fasterxml.jackson.annotation.JsonInclude
import com.r3.ncr.api.model.Customer
import java.time.LocalDateTime
import java.util.*

@JsonInclude(JsonInclude.Include.NON_NULL)
data class CustomerDto(

    val id: String? = null,
    val customerNbr: String?,
    val customerName: String?,
    val contactPerson: String?,
    val primaryEmail: String?,
    val primaryPhone: String?,
    val hqAddressline1: String?,
    val hqAddressline2: String?,
    val hqState: String?,
    val hqCity: String?,
    val hqProvince: String?,
    val hqPostalcode: String?,
    val hqCounty: String?,
    val hqCountry: String?,
    val createdBy: String? = "0",
    val createdAt: LocalDateTime?,
    val updatedAt: LocalDateTime?,
    val active: Boolean? = true,
    val assetCount: Int? = 0,
    val contractCount: Int? = 0,
    val siteCount: Int? = 0,
    val autoMovedAssetCount: Int? = 0

) {

    constructor(id: String?, customerNbr: String?, customerName: String?, assetCount: Int? = 0, contractCount: Int? = 0, siteCount: Int? = 0) : this(
        id = id,
        customerNbr = customerNbr,
        customerName = customerName,
        contactPerson = null,
        primaryEmail= null,
        primaryPhone = null,
        hqAddressline1 = null,
        hqAddressline2 = null,
        hqState = null,
        hqCity = null,
        hqProvince = null,
        hqPostalcode = null,
        hqCounty = null,
        hqCountry = null,
        createdBy = null,
        createdAt = null,
        updatedAt = null,
        active = null,
        assetCount = assetCount,
        contractCount = contractCount,
        siteCount = siteCount,
        autoMovedAssetCount = null
    )

    constructor(customerNbr: String?, customerName: String?) : this("", customerNbr, customerName)
    constructor(id: String) : this(id, "","")
}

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

fun Customer.toCustomerDto(): CustomerDto = CustomerDto(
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
    assetCount = assets.size,
    contractCount = contracts.size,
    siteCount = sites.size
)

