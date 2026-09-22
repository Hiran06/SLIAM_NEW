package com.r3.ncr.api.dto

import com.fasterxml.jackson.annotation.JsonInclude
import com.fasterxml.jackson.annotation.JsonInclude.Include
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

/**
 * Response DTO for Asset Audit API endpoints
 *
 * This DTO is returned when the manual audit job is triggered.
 * The audit job runs asynchronously and processes assets with pending scan status.
 */
@JsonInclude(Include.NON_NULL)
data class AssetAuditResponseDto(
    val status: String = "INITIATED",
    val message: String,
    val initiatedAt: String = LocalDateTime.now().format(DateTimeFormatter.ISO_DATE_TIME),
    val jobDescription: String = "Asset audit job initiated",
    val processedAssets: List<String> = emptyList(),
    val requestId: String? = null
)

/**
 * Enum for audit job status values
 */
enum class AuditJobStatus {
    INITIATED, IN_PROGRESS, COMPLETED, FAILED, LOCKED
}

