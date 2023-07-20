package com.r3.ncr.api.events

import com.r3.ncr.api.enums.FileType
import com.r3.ncr.api.enums.FileUploadStatus
import com.r3.ncr.api.extensions.checkSum
import com.r3.ncr.api.service.AssetAuditService
import com.r3.ncr.api.service.FileUploadLogService
import com.r3.ncr.api.service.ImportExportService
import com.r3.ncr.api.service.support.CachingService
import org.slf4j.Logger
import org.slf4j.LoggerFactory
import org.springframework.context.ApplicationListener
import org.springframework.scheduling.annotation.Async
import org.springframework.stereotype.Component
import java.io.File
import java.nio.file.Paths

@Component
class ProcessPersistedImportEventListener(
    private val fileUploadLogService: FileUploadLogService,
    private val importExportService: ImportExportService,
    private val assetAuditService: AssetAuditService,
    private val cachingService: CachingService
) : ApplicationListener<ProcessPersistedImportEvent> {
    val logger: Logger = LoggerFactory.getLogger(ProcessPersistedImportEventListener::class.java)

    @Async
    override fun onApplicationEvent(event: ProcessPersistedImportEvent) {
        try {
            listOf(
                FileType.customer_site,
                FileType.asset_ib_extract,
                FileType.asset_geotag_scan,
                FileType.service_contract
            ).forEach { fileType ->
                fileUploadLogService.findPersistedImportFiles(fileType).forEach { fileUploadLog ->
                    val persistImportFile = File(Paths.get(fileUploadLog.fileLocation!!, fileUploadLog.srcFile).toUri())
                    val summaryFile = File(Paths.get(fileUploadLog.fileLocation, fileUploadLog.summaryFile).toUri())

                    val executionResponse = importExportService.performImport(
                        fileUploadLog.uploadedBy,
                        fileUploadLog.fileType!!,
                        persistImportFile,
                        summaryFile,
                        fileUploadLog.id!!
                    )
                    logger.info("File Import[${fileUploadLog.fileType}] Execution Response: $executionResponse")
                    fileUploadLogService.updateProgressStatus(
                        fileUploadLog.id,
                        FileUploadStatus.Completed,
                        executionResponse.successCount,
                        executionResponse.failedCount,
                        executionResponse.executionTime,
                        summaryFile.inputStream().checkSum()
                    )
                }
            }
        } finally {
            assetAuditService.auditAssets()
            cachingService.purgeAllCache()
        }
    }
}
