package com.r3.ncr.api.service

import com.r3.ncr.api.enums.FileUploadStatus
import com.r3.ncr.api.extensions.checkSum
import com.r3.ncr.api.service.AssetServiceImpl.Companion.logger
import org.springframework.scheduling.annotation.Async
import org.springframework.stereotype.Service
import java.time.Duration
import java.time.LocalDateTime

@Service
open class AsyncAssetService(
    private val fileUploadLogService: FileUploadLogService,
    private val assetService: AssetService
) {
    init {
        println("AsyncAssetService initialised, fileUploadLogService: $fileUploadLogService")
    }
    @Async
    open fun startAssetListExport(fileId: String, paramMap: MutableMap<String, String>) {
        val startTimeStamp = LocalDateTime.now()
        val fileUploadLog = fileUploadLogService.getById(fileId)

        val customerAssetFile = assetService.exportCustomerAssets(paramMap, fileUploadLog.fileLocation, fileId)
        val totalTimeTaken = Duration.between(startTimeStamp, LocalDateTime.now()).toMillis()
        logger.info("Total time taken for exporting of (fileType,LogId,outputFile,millis) : (${fileUploadLog.fileType?.name}, ${fileUploadLog.id},  $customerAssetFile, $totalTimeTaken)")
        fileUploadLogService.saveFile(
            fileUploadLog.copy(
                srcFile = customerAssetFile.name,
                summaryFile = customerAssetFile.name,
                progressStatus = FileUploadStatus.Completed,
                executionTime = totalTimeTaken,
                srcCheckSum = customerAssetFile.inputStream().use { it.checkSum() }
            )
        )
    }
}