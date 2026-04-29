package com.r3.ncr.api.dto.filter


data class CustomerRequestFilter(

    val searchKeyword: String?,
    val customerNbr: String?,
    val mcns: List<String>? = null,
    val customerName: String?,
    val active: Boolean? = null,

    val sortBy: String? = null,
    val sortOrder: String? = null

)
