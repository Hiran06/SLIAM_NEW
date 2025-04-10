package com.r3.ncr.api.dto

import com.r3.ncr.api.model.CustomerMapAuditLog
import java.time.LocalDateTime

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


fun CustomerMapAuditLog.truncate() = this.copy(
    customerNbr = customerNbr.truncate(50),
    assetClass = assetClass.truncate(10),
    productId = productId?.truncate(20),
    serviceNbr = serviceNbr?.truncate(20),
    serviceDescription = serviceDescription?.truncate(132),
    annualRate = annualRate?.truncate(20),
    coverage = coverage?.truncate(15),
    quoteNbr = quoteNbr?.truncate(50),
    uploadedBy = uploadedBy.truncate(36),
    executionSummary = executionSummary.truncate(512)
)


private fun String.truncate(maxLength: Int): String {
    return if (this.length <= maxLength) {
        this
    } else {
        this.substring(0, maxLength)
    }
}