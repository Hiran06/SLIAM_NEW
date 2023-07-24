package com.r3.ncr.api.events

import com.r3.ncr.api.enums.FileType
import com.r3.ncr.api.enums.FileUploadStatus
import com.r3.ncr.api.enums.FileUploadStatus.*
import com.r3.ncr.api.enums.FileUploadStatus.InProcessQueue
import com.r3.ncr.api.extensions.checkSum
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
import java.util.concurrent.locks.ReentrantLock

@Component
open class ProcessPersistedImportEventListener(
    private val fileUploadLogRepository: FileUploadLogRepository,
    private val importExportService: ImportExportService,
    private val assetAuditService: AssetAuditService,
    private val cachingService: CachingService
) : ApplicationListener<ProcessPersistedImportEvent> {
    val logger: Logger = LoggerFactory.getLogger(ProcessPersistedImportEventListener::class.java)
    private var lock: ReentrantLock = ReentrantLock()

    @Async
    override fun onApplicationEvent(event: ProcessPersistedImportEvent) {
        val isLockAcquired = lock.tryLock()

        if (isLockAcquired) {
            try {
                val persistedFileUploadLogList = fileUploadLogRepository.findByProgressStatus(FilePersisted)
                fileUploadLogRepository.updateProgressStatusByLogIds(
                    persistedFileUploadLogList.map { it.id!! }, InProcessQueue
                )

                listOf(
                    FileType.customer_site,
                    FileType.asset_ib_extract,
                    FileType.asset_geotag_scan,
                    FileType.service_contract
                ).forEach { fileType ->
                    persistedFileUploadLogList.filter { it.fileType == fileType }.forEach { fileUploadLog ->
                        processPersistedFileUpload(fileUploadLog)
                        cachingService.purgeAllCache()
                    }
                }

                assetAuditService.auditAssets()
            } finally {
                lock.unlock()
            }
        } else {
            logger.info("Another Thread already performing the Auditing Job for Asset")
        }
    }

    private fun processPersistedFileUpload(uploadFileLog: FileUploadLog) {
        fileUploadLogRepository.updateProgressStatusByLogIds(
            listOf(uploadFileLog.id!!), InProgress
        )
        val persistImportFile = File(Paths.get(uploadFileLog.fileLocation!!, uploadFileLog.srcFile).toUri())
        val summaryFile = File(Paths.get(uploadFileLog.fileLocation, uploadFileLog.summaryFile).toUri())

        val executionResponse = importExportService.performImport(
            uploadFileLog.uploadedBy, uploadFileLog.fileType!!, persistImportFile, summaryFile, uploadFileLog.id!!
        )
        logger.info("File Import[${uploadFileLog.fileType}] Execution Response: $executionResponse")
        fileUploadLogRepository.saveAndFlush(
            uploadFileLog.copy(
                progressStatus = Completed,
                successCount = executionResponse.successCount,
                failedCount = executionResponse.failedCount,
                executionTime = executionResponse.executionTime,
                summaryCheckSum = summaryFile.inputStream().checkSum()
            )
        )
    }

}
