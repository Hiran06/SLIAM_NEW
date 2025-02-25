package com.r3.ncr.api.dto

import com.r3.ncr.api.model.CustomerMapAuditLog
import java.time.LocalDateTime
import javax.persistence.Column

data class CustomerMapAuditLogDto (
    val id: String?,
    val fileId: String?,
    val customerNbr: String,
    val assetClass: String,
    val productId: String?,
    val serviceNbr: String?,
    val serviceDescription: String?,
    val annualRate: String?,
    val coverage: String?,
    val quoteNbr: String?,
    val uploadedBy: String,
    val uploadedAt: LocalDateTime?,
    val executionStatus: String?,
    val executionSummary: String?
)

fun CustomerMapAuditLog.toDto() = CustomerMapAuditLogDto(
    id = id,
    fileId = fileId,
    customerNbr = customerNbr,
    assetClass = assetClass,
    productId = productId,
    serviceNbr = serviceNbr,
    serviceDescription = serviceDescription,
    annualRate = annualRate,
    coverage = coverage,
    quoteNbr = quoteNbr,
    uploadedBy = uploadedBy,
    uploadedAt = uploadedAt,
    executionStatus = executionStatus,
    executionSummary = executionSummary
)