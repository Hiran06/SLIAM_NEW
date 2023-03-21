package com.r3.ncr.api.dto

import java.time.LocalDateTime

data class ImportExecutionResponse(
    val successCount: Int,
    val failedCount: Int,
    val startTimestamp: LocalDateTime?,
    val executionTime: Long,
    val description: String?,
    val logId: String? = null
) {
    constructor() : this(0,  0, LocalDateTime.now(), 0L, "", "")
}