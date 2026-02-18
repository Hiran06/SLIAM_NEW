package com.r3.ncr.api.events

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
import java.time.Duration
import java.time.LocalDateTime

@Component
class BulkExportEventListener(
    private val fileUploadLogService: FileUploadLogService,
    private val importExportService: ImportExportService
) : ApplicationListener<BulkExportEvent> {
    val logger: Logger = LoggerFactory.getLogger(this::class.java)

    @Async
    override fun onApplicationEvent(event: BulkExportEvent) {
        val startTimeStamp = System.currentTimeMillis()
        val fileUploadLog: FileUploadLog = fileUploadLogService.getById(event.fileLogId)

        val persistExportFile = importExportService.performExport(
            event.importFileType,
            fileUploadLog.fileLocation!!,
            event.fileLogId,
            event.mcns,
            startTimeStamp
        )
        val totalTimeTaken = System.currentTimeMillis() - startTimeStamp
        logger.info("Total time taken for importing of (fileType,LogId,outputFile,millis) : (${event.importFileType.name}, ${event.fileLogId},  $persistExportFile, $totalTimeTaken)")
        fileUploadLogService.saveFile(
            fileUploadLog.copy(
                srcFile = persistExportFile.name,
                summaryFile = persistExportFile.name,
                progressStatus = FileUploadStatus.Completed,
                executionTime = totalTimeTaken,
                srcCheckSum = persistExportFile.inputStream().use { it.checkSum() }
            )
        )
    }
}
