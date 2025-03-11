package com.r3.ncr.api.dto.filter

data class CustomerMapFilter(
    val assetClass: String?,
    val productId: String?,
    val hasProductId: String?,
    val serviceId: String?,
    val coverage: String?,
    val customerNbr: String?,
    val quoteNbr: String?,
    val serviceType: String?,
    val isDeleted: Boolean?
)
