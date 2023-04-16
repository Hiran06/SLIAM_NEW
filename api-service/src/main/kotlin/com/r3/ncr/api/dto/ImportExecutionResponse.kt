package com.r3.ncr.api.dto

import com.r3.ncr.api.enums.FileUploadStatus
import java.time.LocalDateTime

data class ImportExecutionResponse(
    val status: FileUploadStatus,
    val successCount: Int = 0,
    val failedCount: Int = 0,
    val startTimestamp: LocalDateTime? = null,
    val executionTime: Long = 0,
    val description: String? = null,
    val logId: String? = null
) {
    constructor() : this(FileUploadStatus.NonStarted,0,  0, LocalDateTime.now(), 0L, "", "")

    override fun toString(): String {
        return "ImportExecutionResponse(status=$status, successCount=$successCount, failedCount=$failedCount, startTimestamp=$startTimestamp, executionTime=$executionTime, description=$description, logId=$logId)"
    }

}