package com.r3.ncr.api.dto.filter

import com.r3.ncr.cordapp.states.asset.AssetStatus

data class CustomerRequestFilter(

    val searchKeyword: String?,
    val customerNbr: String?,
    val customerName: String?,
    val active: Boolean? = null,

    val sort: List<String>? = null

)
