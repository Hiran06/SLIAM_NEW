package com.r3.ncr.api.dto

import com.fasterxml.jackson.annotation.JsonInclude
import com.r3.ncr.api.enums.FileType
import com.r3.ncr.api.model.FileUploadLog
import java.time.LocalDateTime

@JsonInclude(JsonInclude.Include.NON_NULL)
data class FileUploadLogDto (

    val id: String? = null,
    val fileLocation: String,
    val srcFile: String,
    val summaryFile: String,
    val srcCheckSum: String,
    val summaryCheckSum: String,
    val newCount: Int,
    val updateCount: Int,
    val failedCount: Int,
    val executionTime: Long,
    val fileType: FileType,
    val uploadedBy: String,
    val uploadedAt: LocalDateTime

)

fun FileUploadLog.toFileUploadLogDto(): FileUploadLogDto {
    return FileUploadLogDto(
        id = id,
        fileLocation = fileLocation,
        srcFile = srcFile,
        summaryFile = summaryFile,
        srcCheckSum = srcCheckSum,
        summaryCheckSum = summaryCheckSum,
        newCount = newCount,
        updateCount = updateCount,
        failedCount = failedCount,
        executionTime = executionTime,
        fileType = fileType,
        uploadedBy = uploadedBy,
        uploadedAt = uploadedAt
    )
}