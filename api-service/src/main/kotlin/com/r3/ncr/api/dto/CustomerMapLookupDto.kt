package com.r3.ncr.api.dto

data class CustomerMapLookupDto(
    val coverageCodes: List<String>,
    val productIds: List<String>,
    val serviceNbrs: List<String>,
    val serviceTypes: Map<String, List<String>>
) 