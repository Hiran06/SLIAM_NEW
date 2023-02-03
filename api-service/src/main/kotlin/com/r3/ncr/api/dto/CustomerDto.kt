package com.r3.ncr.api.dto

import com.r3.ncr.api.model.Customer
import com.r3.ncr.api.model.User
import java.time.LocalDateTime

data class CustomerDto(

    val id: String? = null,
    val customerNbr: String,
    val name: String,
    val contactPersonName: String,
    val primaryEmail: String,
    val primaryPhone: String,
    val hqAddressline1: String,
    val hqAddressline2: String,
    val hqState: String,
    val hqCity: String,
    val hqPostalcode: String,
    val hqCountry: String,
    val createdBy: String,
    val createdAt: LocalDateTime,
    val updatedAt: LocalDateTime,
    val isactive: Boolean = true

)

fun CustomerDto.toModel(createdBy: String) = Customer(
    id = id,
    customerNbr = customerNbr,
    name = name,
    contactPersonName = contactPersonName,
    primaryEmail = primaryEmail,
    primaryPhone = primaryPhone,
    hqAddressline1 = hqAddressline1,
    hqAddressline2 = hqAddressline2,
    hqState = hqState,
    hqCity = hqCity,
    hqPostalcode = hqPostalcode,
    hqCountry = hqCountry,
    createdBy = createdBy,
    updatedBy = createdBy,
    createdAt = createdAt ?: LocalDateTime.now(),
    updatedAt = updatedAt ?: LocalDateTime.now(),
    isactive = isactive?: true,
    isdeleted = false
    )
