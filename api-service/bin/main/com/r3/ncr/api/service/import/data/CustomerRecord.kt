package com.r3.ncr.api.service.import.data

import com.r3.ncr.api.dto.CustomerDto
import com.r3.ncr.api.model.Customer
import java.time.LocalDateTime

data class CustomerRecord(

    val customerNbr: String?,
    val customerName: String?,
    val contactPerson: String?,
    val primaryEmail: String?,
    val primaryPhone: String?,
    val hqAddressLine1: String?,
    val hqAddressLine2: String?,
    val hqState: String?,
    val hqCity: String?,
    val hqProvince: String?,
    val hqPostalCode: String?,
    val hqCounty: String?,
    val hqCountry: String?,
    val active: Boolean

)

fun CustomerRecord.toModel(id: String, createdBy: String) = Customer(
    id = id,
    customerNbr = customerNbr!!,
    customerName = customerName!!,
    contactPerson = contactPerson!!,
    primaryEmail = primaryEmail!!,
    primaryPhone = primaryPhone!!,
    hqAddressline1 = hqAddressLine1!!,
    hqAddressline2 = hqAddressLine2!!,
    hqState = hqState,
    hqCity = hqCity,
    hqProvince = hqProvince,
    hqPostalcode = hqPostalCode!!,
    hqCounty = hqCounty!!,
    hqCountry = hqCountry!!,
    createdBy = createdBy,
    updatedBy = createdBy,
    createdAt = LocalDateTime.now(),
    updatedAt = LocalDateTime.now(),
    isactive = active ?: true,
    isdeleted = false
)

fun Customer.toUpdatedModel(modifiedBy: String, customerRecord: CustomerRecord) = Customer(
    id = id,
    customerNbr = customerNbr,
    customerName = customerRecord.customerName!!,
    contactPerson = customerRecord.contactPerson!!,
    primaryEmail = customerRecord.primaryEmail!!,
    primaryPhone = customerRecord.primaryPhone!!,
    hqAddressline1 = customerRecord.hqAddressLine1!!,
    hqAddressline2 = customerRecord.hqAddressLine2!!,
    hqState = customerRecord.hqState,
    hqCity = customerRecord.hqCity,
    hqProvince = customerRecord.hqProvince,
    hqPostalcode = customerRecord.hqPostalCode!!,
    hqCounty = customerRecord.hqCounty!!,
    hqCountry = customerRecord.hqCountry!!,
    createdBy = createdBy,
    updatedBy = modifiedBy,
    createdAt = createdAt,
    updatedAt = LocalDateTime.now(),
    isactive = customerRecord.active ?: true,
    isdeleted = false
)