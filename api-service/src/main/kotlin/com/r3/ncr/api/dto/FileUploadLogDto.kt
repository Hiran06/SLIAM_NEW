package com.r3.ncr.api.dto

import com.fasterxml.jackson.annotation.JsonInclude
import com.r3.ncr.api.enums.FileImpexAction
import com.r3.ncr.api.enums.FileType
import com.r3.ncr.api.enums.FileUploadStatus
import com.r3.ncr.api.model.FileUploadLog
import java.time.LocalDateTime

@JsonInclude(JsonInclude.Include.NON_NULL)
data class FileUploadLogDto (

    val id: String? = null,
    val fileLocation: String? = null,
    val srcFile: String? = null,
    val summaryFile: String? = null,
    val srcCheckSum: String? = null,
    val summaryCheckSum: String? = null,
    val successCount: Int,
    val failedCount: Int,
    val executionTime: Long,
    val fileType: FileType?,
    val uploadedBy: String? = null,
    val uploadedAt: LocalDateTime,
    val progressStatus: FileUploadStatus?,
    val action: FileImpexAction? = null,
    val remark: String? = null

)

fun FileUploadLog.toFileUploadLogDto(): FileUploadLogDto {
    return FileUploadLogDto(
        id = id,
        fileLocation = null,
        srcFile = srcFile,
        summaryFile = summaryFile,
        srcCheckSum = srcCheckSum,
        summaryCheckSum = summaryCheckSum,
        successCount = successCount,
        failedCount = failedCount,
        executionTime = executionTime,
        fileType = fileType,
        uploadedBy = uploadedBy,
        uploadedAt = uploadedAt,
        progressStatus = progressStatus,
        action = action,
        remark = remark
    )
}