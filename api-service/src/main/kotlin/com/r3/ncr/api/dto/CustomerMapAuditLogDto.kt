package com.r3.ncr.api.dto

data class CustomerMapAuditLogDto (
    val id: String?,
    val customerNbr: String,
    val assetClass: String,
    val productId: String?,
    val serviceNbr: String?,
    val serviceDescription: String?,
    val annualRate: String?,
    val coverage: String?,
    val quoteNbr: String?,
    val createdBy: String,
    val updatedBy: String,
    val createdAt: String?,
    val updatedAt: String?,
    val isActive: Boolean,
    val isDeleted: Boolean
)