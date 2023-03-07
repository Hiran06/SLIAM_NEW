package com.r3.ncr.api.service.import.data

data class CustomerRecord(

    val customerNbr: String?,
    val customerName: String?,
    val contactPerson: String?,
    val primaryEmail: String?,
    val primaryPhone: String?,
    val hqAddressline1: String?,
    val hqAddressline2: String?,
    val hqState: String?,
    val hqCity: String?,
    val hqPostalcode: String?,
    val hqCountry: String?

)
