package com.r3.ncr.api.dto

import java.time.LocalDateTime

data class ImportExecutionResponse(
    val newCount: Int,
    val updateCount: Int,
    val failedCount: Int,
    val startTimestamp: LocalDateTime?,
    val executionTime: Long,
    val description: String?
) {

    constructor() : this(0, 0, 0, LocalDateTime.now(), 0L, "")
}