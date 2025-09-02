package com.r3.ncr.api.service.import.data

import com.r3.ncr.api.model.Customer
import com.r3.ncr.api.model.CustomerSiteRaw
import java.time.LocalDateTime

data class CustomerRecord(

    val customerNbr: String?,
    val customerName: String? = null,
    val operatingUnit: String? = null,
    val accountName: String? = null,
    val ncrIndustry: String? = null,
    val contactPerson: String? = null,
    val primaryEmail: String? = null,
    val primaryPhone: String? = null,
    val hqAddressLine1: String? = null,
    val hqAddressLine2: String? = null,
    val hqState: String? = null,
    val hqCity: String? = null,
    val hqProvince: String? = null,
    val hqPostalCode: String? = null,
    val hqCounty: String? = null,
    val hqCountry: String? = null,
    val active: Boolean? = true

){
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other == null || javaClass != other.javaClass) return false

        other as CustomerRecord

        if (customerName != other.customerName) return false
        if (customerNbr != other.customerNbr) return false
        if (accountName != other.accountName) return false
        return operatingUnit == other.operatingUnit
    }

    override fun hashCode(): Int {
        var result = customerName?.hashCode() ?: 0
        result = 31 * result + (customerNbr?.hashCode() ?: 0)
        result = 31 * result + (operatingUnit?.hashCode() ?: 0)
        result = 31 * result + (accountName?.hashCode() ?: 0)
        return result
    }
}

fun CustomerRecord.toModel(createdBy: String) = Customer(
    id = null,
    customerNbr = customerNbr!!,
    customerName = customerName!!,
    contactPerson = contactPerson,
    primaryEmail = primaryEmail,
    primaryPhone = primaryPhone,
    hqAddressline1 = hqAddressLine1,
    hqAddressline2 = hqAddressLine2,
    hqState = hqState,
    hqCity = hqCity,
    hqProvince = hqProvince,
    hqPostalcode = hqPostalCode,
    hqCounty = hqCounty,
    hqCountry = hqCountry,
    createdBy = createdBy,
    updatedBy = createdBy,
    createdAt = LocalDateTime.now(),
    updatedAt = LocalDateTime.now(),
    isactive = active ?: false,
    isdeleted = false,
    operatingUnit = operatingUnit,
    accountName = accountName,
    ncrIndustry = ncrIndustry
)

fun Customer.toUpdatedModel(modifiedBy: String, customerRecord: CustomerRecord) = Customer(
    id = id,
    customerNbr = customerNbr,
    customerName = customerRecord.customerName!!,
    contactPerson = customerRecord.contactPerson,
    primaryEmail = customerRecord.primaryEmail,
    primaryPhone = customerRecord.primaryPhone,
    hqAddressline1 = customerRecord.hqAddressLine1,
    hqAddressline2 = customerRecord.hqAddressLine2,
    hqState = customerRecord.hqState,
    hqCity = customerRecord.hqCity,
    hqProvince = customerRecord.hqProvince,
    hqPostalcode = customerRecord.hqPostalCode,
    hqCounty = customerRecord.hqCounty,
    hqCountry = customerRecord.hqCountry,
    createdBy = createdBy,
    updatedBy = modifiedBy,
    createdAt = createdAt,
    updatedAt = LocalDateTime.now(),
    isactive = customerRecord.active?: false,
    isdeleted = false,
    operatingUnit = operatingUnit,
    accountName = accountName,
    ncrIndustry = ncrIndustry
)

fun CustomerRecord.toRawModel(siteNbr: String) = CustomerSiteRaw(
    id = null,
    siteNbr = siteNbr,
    customerNbr = customerNbr,
    customerName = customerName,
    operatingUnit = operatingUnit,
    accountName = accountName,
)

fun CustomerSiteRaw.toUpdateRawModel(customerRecord: CustomerRecord) = this.copy(
    customerNbr = customerRecord.customerNbr,
    customerName = customerRecord.customerName,
    operatingUnit = customerRecord.operatingUnit,
    accountName = customerRecord.accountName,
)