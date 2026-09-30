package com.r3.ncr.api.events

import com.r3.ncr.api.dto.ImportExecutionResponse
import com.r3.ncr.api.enums.FileType
import com.r3.ncr.api.enums.FileUploadStatus.*
import com.r3.ncr.api.enums.FileUploadStatus.InProcessQueue
import com.r3.ncr.api.extensions.checkSum
import com.r3.ncr.api.extensions.formatMessage
import com.r3.ncr.api.model.FileUploadLog
import com.r3.ncr.api.repository.FileUploadLogRepository
import com.r3.ncr.api.service.AssetAuditService
import com.r3.ncr.api.service.ImportExportService
import com.r3.ncr.api.service.support.CachingService
import org.slf4j.Logger
import org.slf4j.LoggerFactory
import org.springframework.context.ApplicationListener
import org.springframework.scheduling.annotation.Async
import org.springframework.stereotype.Component
import java.io.File
import java.nio.file.Paths
import java.time.LocalDateTime
import java.util.concurrent.TimeUnit
import java.util.concurrent.locks.ReentrantLock

@Component
open class ProcessPersistedImportEventListener(
    private val fileUploadLogRepository: FileUploadLogRepository,
    private val importExportService: ImportExportService,
    private val assetAuditService: AssetAuditService,
    private val cachingService: CachingService
) : ApplicationListener<ProcessPersistedImportEvent> {
    val logger: Logger = LoggerFactory.getLogger(ProcessPersistedImportEventListener::class.java)
    private var importLock: ReentrantLock = ReentrantLock()

    @Async
    override fun onApplicationEvent(event: ProcessPersistedImportEvent) {
        val isLockAcquired = importLock.tryLock(60, TimeUnit.MINUTES)
        if (isLockAcquired) {
            try {
                val persistedFileUploadLogList = fileUploadLogRepository.findByProgressStatus(FilePersisted)
                if (persistedFileUploadLogList.isNotEmpty()) {
                    fileUploadLogRepository.updateProgressStatusByLogIds(
                        persistedFileUploadLogList.map { it.id!! }, InProcessQueue
                    )

                    listOf(
                        FileType.ServiceCoverage,
                        FileType.PIDMaster,
                        FileType.ServiceType,
                        FileType.AssetClassServiceMap,
                        FileType.customer_site,
                        FileType.asset_ib_extract,
                        FileType.asset_geotag_scan,
                        FileType.service_contract
                    ).forEach { fileType ->
                        persistedFileUploadLogList.filter { it.fileType == fileType }.forEach { fileUploadLog ->
                            processPersistedFileUpload(fileUploadLog)
                            cachingService.purgeCacheScope(
                                purgeCustomers = fileType == FileType.customer_site,
                                purgeSites = fileType == FileType.customer_site,
                                purgeAssetClassService = fileType == FileType.AssetClassServiceMap,
                                purgeAssets = fileType in setOf(
                                    FileType.asset_ib_extract,
                                    FileType.asset_geotag_scan,
                                    FileType.service_contract
                                )
                            )
                        }
                    }
                } else {
                    logger.info("No pending file for processing")
                }
            } catch (e: Exception) {
                logger.error("Error while processing file upload", e)
            } finally {
                importLock.unlock()
                assetAuditService.auditAssets()
            }
        } else {
            logger.info("Another Thread already performing the upload processing")
        }
    }

    private fun processPersistedFileUpload(uploadFileLog: FileUploadLog) {
        fileUploadLogRepository.updateProgressStatusByLogIds(
            listOf(uploadFileLog.id!!), InProgress
        )
        val persistImportFile = File(Paths.get(uploadFileLog.fileLocation!!, uploadFileLog.srcFile).toUri())
        val summaryFile = File(Paths.get(uploadFileLog.fileLocation, uploadFileLog.summaryFile).toUri())

        val executionResponse =
            try {
                importExportService.performImport(
                    uploadFileLog.uploadedBy,
                    uploadFileLog.fileType!!,
                    persistImportFile,
                    summaryFile,
                    uploadFileLog.id,
                    uploadFileLog.isFullUpload
                )
            } catch (e: Exception) {
                logger.error("Error importing ")
                ImportExecutionResponse(
                    Failed,
                    0,
                    0,
                    LocalDateTime.now(),
                    0,
                    "Failed to upload. Error - " + e.formatMessage()
                )
            }


        logger.info("File Import[${uploadFileLog.fileType}] Execution Response: $executionResponse")

        if(executionResponse!=null) {
            fileUploadLogRepository.saveAndFlush(
                uploadFileLog.copy(
                    progressStatus = executionResponse.status,
                    successCount = executionResponse.successCount,
                    failedCount = executionResponse.failedCount,
                    executionTime = executionResponse.executionTime,
                    summaryCheckSum = if (summaryFile.exists()) {
                        summaryFile.inputStream().use { it.checkSum() }
                    } else null,
                    remark = executionResponse.description
                )
            )
        }
    }

}
