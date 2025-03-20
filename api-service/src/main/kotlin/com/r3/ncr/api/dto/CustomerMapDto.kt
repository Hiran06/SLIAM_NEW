package com.r3.ncr.api.dto

import com.r3.ncr.api.model.AssetClassServiceMap
import com.r3.ncr.api.model.ServiceType
import java.time.LocalDateTime

class CustomerMapDto(
    var id: String? = null,
    val customerNbr: String,
    val assetClass: String,
    val productId: String?,
    val serviceId: ServiceTypeDto,
    val annualRate: String?,
    val coverage: String?,
    val quoteNbr: String?,
    val createdBy: String,
    val updatedBy: String,
    val createdAt: LocalDateTime?,
    val updatedAt: LocalDateTime?,
    val isactive: Boolean = true,
    val isdeleted: Boolean = false
)

fun AssetClassServiceMap.toCustomerMapDto() = CustomerMapDto(
    id = id,
    customerNbr = customerNbr,
    assetClass = assetClass,
    productId = productId,
    serviceId = serviceId?.toDto()!!,
    annualRate = annualRate?.toPlainString(),
    coverage = coverage,
    quoteNbr = quoteNbr,
    createdBy = createdBy,
    updatedBy = updatedBy,
    createdAt = createdAt,
    updatedAt = updatedAt,
    isactive = isactive,
    isdeleted = isdeleted
)