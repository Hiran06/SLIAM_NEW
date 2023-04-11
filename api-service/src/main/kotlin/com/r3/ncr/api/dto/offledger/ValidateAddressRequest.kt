package com.r3.ncr.api.dto.offledger

import com.fasterxml.jackson.annotation.JsonInclude

@JsonInclude(JsonInclude.Include.NON_NULL)
data class ValidateAddressRequest(
    val address: Address,
    val previousResponseId: String? = null
)

data class Address(
    val regionCode: String?,
    val postalCode: String?,
    val locality: String? = null,
    val administrativeArea: String? = null,
    val addressLines: MutableList<String> = mutableListOf()
)
