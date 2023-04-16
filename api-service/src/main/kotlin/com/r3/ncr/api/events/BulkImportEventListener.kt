package com.r3.ncr.api.events

import com.r3.ncr.api.config.SecurityRole
import com.r3.ncr.api.dto.ImportExecutionResponse
import com.r3.ncr.api.enums.FileType
import com.r3.ncr.api.enums.FileUploadStatus
import com.r3.ncr.api.model.FileUploadLog
import com.r3.ncr.api.service.FileUploadLogService
import com.r3.ncr.api.service.ImportExportService
import com.r3.ncr.api.utils.ImpexUtil
import org.slf4j.Logger
import org.slf4j.LoggerFactory
import org.springframework.context.ApplicationListener
import org.springframework.scheduling.annotation.Async
import org.springframework.stereotype.Component
import java.io.File

@Component
class BulkImportEventListener(
    private val fileUploadLogService: FileUploadLogService,
    private val importExportService: ImportExportService
) : ApplicationListener<BulkImportEvent> {
    val logger: Logger = LoggerFactory.getLogger(BulkImportEventListener::class.java)

    @Async
    override fun onApplicationEvent(event: BulkImportEvent) {

        val fileUploadLog: FileUploadLog = fileUploadLogService.getById(event.fileLogId)
        val persistImportFile = File(fileUploadLog.fileLocation+"/"+fileUploadLog.srcFile)
        val summaryFile = File(fileUploadLog.fileLocation+"/"+fileUploadLog.summaryFile)

        val executionResponse: ImportExecutionResponse = importExportService.performImport(SecurityRole.NCR_ADMIN.name, event.importFileType, persistImportFile, summaryFile, event.fileLogId)
        logger.info("File Import Execution Response: $executionResponse")
        fileUploadLogService.updateProgressStatus(
            event.fileLogId,
            FileUploadStatus.Completed,
            executionResponse.successCount,
            executionResponse.failedCount,
            executionResponse.executionTime,
            ImpexUtil.getCheckSum(summaryFile.inputStream())
        )
    }
}
