package com.r3.ncr.api.events

import com.r3.ncr.api.dto.ImportExecutionResponse
import com.r3.ncr.api.enums.FileUploadStatus
import com.r3.ncr.api.extensions.checkSum
import com.r3.ncr.api.model.FileUploadLog
import com.r3.ncr.api.service.FileUploadLogService
import com.r3.ncr.api.service.ImportExportService
import org.slf4j.Logger
import org.slf4j.LoggerFactory
import org.springframework.context.ApplicationListener
import org.springframework.scheduling.annotation.Async
import org.springframework.stereotype.Component
import java.io.File
import java.nio.file.Paths

@Component
class BulkImportEventListener(
    private val fileUploadLogService: FileUploadLogService,
    private val importExportService: ImportExportService
) : ApplicationListener<BulkImportEvent> {
    val logger: Logger = LoggerFactory.getLogger(BulkImportEventListener::class.java)

    @Async
    override fun onApplicationEvent(event: BulkImportEvent) {

        val fileUploadLog: FileUploadLog = fileUploadLogService.getById(event.fileLogId)
        val persistImportFile = File(Paths.get(fileUploadLog.fileLocation!!, fileUploadLog.srcFile).toUri())
        val summaryFile = File(Paths.get(fileUploadLog.fileLocation, fileUploadLog.summaryFile).toUri())

        val executionResponse: ImportExecutionResponse? = importExportService.performImport(
            fileUploadLog.uploadedBy,
            event.importFileType,
            persistImportFile,
            summaryFile,
            event.fileLogId
        )
        logger.info("File Import[${event.importFileType}] Execution Response: $executionResponse")
        summaryFile.inputStream().use {
            fileUploadLogService.updateProgressStatus(
                event.fileLogId,
                FileUploadStatus.Completed,
                executionResponse?.successCount ?: 0,
                executionResponse?.failedCount ?: 0,
                executionResponse?.executionTime ?: 0,
                it.checkSum()
            )
        }
    }
}
