package com.r3.ncr.api.dto

import com.fasterxml.jackson.annotation.JsonInclude

@JsonInclude(JsonInclude.Include.NON_NULL)
data class Address(

    val addressLine1: String?,
    val addressLine2: String?,
    val city: String,
    val state: String,
    val province: String,
    val postalCode: String,
    val country: String

)