package com.r3.ncr.api.service.import.geotag

import com.r3.ncr.api.dto.ImportExecutionResponse
import com.r3.ncr.api.enums.FileUploadStatus
import com.r3.ncr.api.extensions.formatMessage
import com.r3.ncr.api.repository.FileUploadLogRepository
import com.r3.ncr.api.service.AssetAuditService
import com.r3.ncr.api.service.import.cfs.ExecutionStats
import com.r3.ncr.api.service.import.cfs.MCNExtractBulkImporterBase
import com.r3.ncr.api.utils.CsvUtils
import org.apache.commons.csv.CSVFormat
import org.apache.commons.csv.CSVParser
import org.apache.commons.csv.CSVPrinter
import org.slf4j.Logger
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Value
import org.springframework.stereotype.Component
import java.io.File
import java.time.Duration
import java.time.LocalDateTime

@Component
class AssetGeotagScanBulkImporterV2(
    private val assetAuditService: AssetAuditService,
    private val fileUploadLogRepository: FileUploadLogRepository
): AssetGeotagScanBulkImporterBase() {
    private val logger: Logger = LoggerFactory.getLogger(this::class.java)

    @Value("\${uploads-dir}")
    private val uploadDir = "uploads"

    @Value("\${asset-geo-tag-batch-size}")
    private val assetBatchSize: Int = 100

    private val BATCH_SIZE = 1000
    private val executionResultBuffer = mutableListOf<ExecutionResult?>()

    override fun processImportFile(
        modifiedBy: String,
        importFile: File,
        summaryFile: File,
        fileId: String,
        isFullUpload: Boolean
    ): ImportExecutionResponse? {
        validateImportFileLocation(uploadDir, importFile)

        val startTimeStamp = LocalDateTime.now()
        var successCount = -1
        var failedCount = -1
        var isReset = false
        cleanUp()

        importFile.bufferedReader().use { inBufferedReader ->
            summaryFile.bufferedWriter().use { outBufferedWriter ->
                prepareSummaryHeader(inBufferedReader, outBufferedWriter, 1) //To Skip Source Headers & write

                CSVParser(
                    inBufferedReader, CSVFormat.Builder.create().setHeader(AssetGeoTagScanHeader::class.java).build()
                ).use { csvParser ->
                    CSVPrinter(outBufferedWriter, CSVFormat.Builder.create().build()).use { csvPrinter ->
                        val executionStats = processImport(csvParser, csvPrinter, fileId, modifiedBy, startTimeStamp)
                        if(executionStats == null) isReset = true
                        else{
                            successCount = executionStats.successCount
                            failedCount = executionStats.failedCount
                        }
                    }
                }
            }
        }

        cleanUp()
        return if(isReset){
            null
        }
        else {
            ImportExecutionResponse(
                status = FileUploadStatus.Completed,
                successCount = successCount,
                failedCount = failedCount,
                startTimestamp = startTimeStamp,
                executionTime = Duration.between(startTimeStamp, LocalDateTime.now()).toMillis(),
                description = FileUploadStatus.Completed.name
            )
        }
    }

    private fun cleanUp(){
        executionResultBuffer.clear()
    }

    private fun processImport(
        csvParser: CSVParser, csvPrinter: CSVPrinter, fileId: String, modifiedBy: String, startTimeStamp: LocalDateTime
    ): ExecutionStats? {
        var executionStats = ExecutionStats(0, 0, startTimeStamp)
        val batch = mutableListOf<BatchRecord?>()

        for (csvRecord in csvParser) {
            try {
                if (isResetRequested) {
                    assetAuditService.waitForFlushAssets()
                    return null
                }

                val assetScanRecord = createAssetScanRecord(csvRecord)
                validateRecord(assetScanRecord)
                batch.add(BatchRecord(csvRecord, assetScanRecord))
                executionResultBuffer.add(null)

            } catch (e: Exception) {
                batch.add(null)
                executionResultBuffer.add(
                    ExecutionResult(
                        ExecutionStatus.FAILED,
                        StringBuilder("Cause: " + e.message + (e.cause?.let { " # " + it.toString() + (it.cause ?: "") }?: "")),
                        csvRecord
                    )
                )
                logger.info("Record failed: Cause: " + e.formatMessage())
            }
            if(batch.size == BATCH_SIZE){
                executionStats = processBatch(batch, executionStats, fileId, modifiedBy, csvPrinter)
            }
        }
        if(batch.isNotEmpty()){
            executionStats = processBatch(batch, executionStats, fileId, modifiedBy, csvPrinter)
        }
        return executionStats
    }

    private fun processBatch(
        batchRecords: MutableList<BatchRecord?>, executionStats: ExecutionStats,
        fileId: String, modifiedBy: String, csvPrinter: CSVPrinter
    ): ExecutionStats {
        loadBatchData()

        batchRecords.forEachIndexed { index, batchRecord ->
            try {
                if (batchRecord == null) executionStats.failedCount++
                else {
                    //processRecord(batchRecord, fileId, modifiedBy, index)
                    executionStats.successCount++
                }
            }catch (e: Exception){
                executionStats.failedCount++
                executionResultBuffer[index] = ExecutionResult(
                    MCNExtractBulkImporterBase.ExecutionStatus.FAILED,
                    StringBuilder("Cause: " + e.message + (e.cause?.let { " # " + it.toString() + (it.cause ?: "") }?: "")),
                    batchRecord!!.csvRecord
                )
                logger.info("Record Validation Failed: Cause: " +e.formatMessage())
            }
        }

        updateExecutionStats(fileId, executionStats.successCount, executionStats.failedCount, executionStats.startTimeStamp)
        flushExecutionSummary(executionResultBuffer, csvPrinter)
        executionResultBuffer.clear()
        batchRecords.clear()
        //flushDbUpdates()

        return executionStats
    }

    private fun loadBatchData(){

    }

    private fun processRecord(){

    }

    private fun updateExecutionStats(fileId: String, successCount: Int, failedCount: Int, startTimeStamp: LocalDateTime){
        fileUploadLogRepository.updateProgressStatus(
            fileId = fileId,
            progressStatus = FileUploadStatus.InProgress,
            successCount = successCount,
            failedCount = failedCount,
            executionTime = Duration.between(startTimeStamp, LocalDateTime.now()).toMillis()
        )
        logger.info("${successCount + failedCount} Record processed successCount: $successCount failedCount: $failedCount")
    }

    private fun flushExecutionSummary(executionResults: List<ExecutionResult?>, csvPrinter: CSVPrinter){
        executionResults.forEach { executionResult ->
            csvPrinter.printRecord(
                *executionResult!!.csvRecord.map { CsvUtils.escapeAndSanitizeCsvField(it) }.toList().toTypedArray(),
                CsvUtils.escapeAndSanitizeCsvField(executionResult.executionStatus.value),
                CsvUtils.escapeAndSanitizeCsvField(executionResult.executionSummary.toString())
            )
        }
        csvPrinter.flush()
    }
}