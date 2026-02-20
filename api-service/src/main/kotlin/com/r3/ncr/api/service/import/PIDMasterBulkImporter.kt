package com.r3.ncr.api.service.import

import com.r3.ncr.api.dto.ImportExecutionResponse
import com.r3.ncr.api.enums.FileUploadStatus
import com.r3.ncr.api.exception.RecordValidationFailedException
import com.r3.ncr.api.extensions.formatMessage
import com.r3.ncr.api.extensions.validate
import com.r3.ncr.api.model.PIDMaster
import com.r3.ncr.api.repository.AssetClassServiceMapRepository
import com.r3.ncr.api.repository.FileUploadLogRepository
import com.r3.ncr.api.repository.PIDMasterRepository
import com.r3.ncr.api.utils.CsvUtils
import org.apache.commons.csv.CSVFormat
import org.apache.commons.csv.CSVParser
import org.apache.commons.csv.CSVPrinter
import org.apache.commons.csv.CSVRecord
import org.slf4j.Logger
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Value
import org.springframework.stereotype.Component
import java.io.File
import java.time.Duration
import java.time.LocalDateTime
import kotlin.collections.set

@Component
class PIDMasterBulkImporter(
    private val pidMasterRepository: PIDMasterRepository,
    private val fileUploadLogRepository: FileUploadLogRepository,
    private val assetServiceClassRepository: AssetClassServiceMapRepository
): BaseBulkImporter() {
    private val logger: Logger = LoggerFactory.getLogger(this::class.java)
    private val emptyLine = ",,";

    private val BATCH_SIZE = 500
    private var pidRecords =  mutableMapOf<String?, PIDMaster>()
    private var pidBatchCache = mutableSetOf<PIDMaster>()

    private enum class PIDMasterHeader {
        PID, PIDDescription, PIDBucket
    }

    private enum class ExecutionStatus(val value: String) {
        SUCCESS("Success"),
        FAILED("Fail"),
        SKIPPED("Skipped")
    }

    @Value("\${uploads-dir}")
    private val uploadDir = "uploads"

    override fun processImportFile(
        modifiedBy: String,
        importFile: File,
        summaryFile: File,
        fileId: String,
        isFullUpload: Boolean
    ): ImportExecutionResponse? {
        val recordCount = pidMasterRepository.count()

        return if(recordCount == 0L){
            processFreshImport(modifiedBy, importFile, summaryFile, fileId)
        } else{
            processUpdateImport(modifiedBy, importFile, summaryFile, fileId)
        }
    }

    private fun processFreshImport(
        modifiedBy: String, importFile: File, summaryFile: File, fileId: String
    ): ImportExecutionResponse? {
        var successCount = 0
        var failedCount = 0
        val startTimeStamp = LocalDateTime.now()
        val pidCache = mutableSetOf<String>()
        val pidList = mutableListOf<PIDMaster>()

        validateImportFileLocation(uploadDir, importFile)

        importFile.bufferedReader().use { inBufferedReader ->
            summaryFile.bufferedWriter().use { outBufferedWriter ->
                prepareSummaryHeader(inBufferedReader, outBufferedWriter, 1) //To Skip Source Headers & write

                CSVParser(
                    inBufferedReader,
                    CSVFormat.Builder.create()
                        .setHeader(PIDMasterHeader::class.java).build()
                ).use { csvParser ->
                    CSVPrinter(outBufferedWriter, CSVFormat.Builder.create().build()).use { csvPrinter ->
                        for (csvRecord in csvParser) {
                            if(isResetRequested) return null

                            var executionStatus = ExecutionStatus.FAILED
                            var executionSummary = "N/A"

                            try {
                                val productId = csvRecord.get(PIDMasterHeader.PID)
                                val productDescription = csvRecord.get(PIDMasterHeader.PIDDescription)
                                val productBucket = csvRecord.get(PIDMasterHeader.PIDBucket)

                                if (validateRecord(csvRecord)) {
                                    if (!(pidCache.contains(productId))) {
                                        pidCache.add(productId)
                                        pidList.add(
                                            PIDMaster(
                                                productId = productId,
                                                productDescription = productDescription,
                                                productBucket = productBucket,
                                                createdBy = modifiedBy,
                                                updatedBy = modifiedBy
                                            )
                                        )
                                        if(pidList.size == BATCH_SIZE) {
                                            pidMasterRepository.saveAll(pidList)
                                            pidMasterRepository.flush()
                                            pidList.clear()
                                        }

                                        successCount++
                                        executionStatus = ExecutionStatus.SUCCESS
                                        executionSummary = "New Record Added, Timestamp: ${LocalDateTime.now()}"
                                    }else{
                                        failedCount++
                                        executionSummary = "Record failed: Duplicate Record"
                                        logger.info("Record failed: Cause: Duplicate Record")
                                    }
                                }

                                val totalCount = successCount + failedCount
                                if (totalCount % BATCH_SIZE == 0) {
                                    fileUploadLogRepository.updateProgressStatus(
                                        fileId = fileId,
                                        progressStatus = FileUploadStatus.InProgress,
                                        successCount = successCount,
                                        failedCount = failedCount,
                                        executionTime = Duration.between(startTimeStamp, LocalDateTime.now()).toMillis()
                                    )
                                    logger.info("$totalCount Record processed successCount: $successCount failedCount: $failedCount")
                                }

                            }catch (e: Exception){
                                failedCount++
                                executionSummary =
                                    "Warning: " + e.message + " # " + (e.cause?.let { it.toString() + (it.cause ?: "") }
                                        ?: "")
                                logger.info("Record failed: Cause: " + e.formatMessage())
                            }

                            csvPrinter.printRecord(
                                *csvRecord.map { CsvUtils.escapeAndSanitizeCsvField(it) }.toList().toTypedArray(),
                                CsvUtils.escapeAndSanitizeCsvField(executionStatus.value),
                                CsvUtils.escapeAndSanitizeCsvField(executionSummary)
                            )
                        }
                        if(pidList.isNotEmpty()) {
                            pidMasterRepository.saveAll(pidList)
                            pidMasterRepository.flush()
                            pidList.clear()
                        }
                    }
                }
            }
        }
        return ImportExecutionResponse(
            FileUploadStatus.Completed,
            successCount,
            failedCount,
            startTimeStamp,
            Duration.between(startTimeStamp, LocalDateTime.now()).toMillis(),
            FileUploadStatus.Completed.name
        )
    }

    private fun processUpdateImport(
        modifiedBy: String, importFile: File, summaryFile: File, fileId: String
    ): ImportExecutionResponse? {
        var successCount = 0
        var failedCount = 0
        val startTimeStamp = LocalDateTime.now()
        val csvBatchCache = mutableSetOf<CSVRecord>()

        validateImportFileLocation(uploadDir, importFile)

        if(validateUpdateImport(importFile, summaryFile)){
            pidMasterRepository.updateProcessedStatus(false)

            importFile.bufferedReader().use { inBufferedReader ->
                summaryFile.bufferedWriter().use { outBufferedWriter ->
                    prepareSummaryHeader(inBufferedReader, outBufferedWriter, 1) //To Skip Source Headers & write

                    CSVParser(
                        inBufferedReader,
                        CSVFormat.Builder.create()
                            .setHeader(PIDMasterHeader::class.java).build()
                    ).use { csvParser ->
                        CSVPrinter(outBufferedWriter, CSVFormat.Builder.create().build()).use { csvPrinter ->
                            for (csvRecord in csvParser) {
                                if(isResetRequested) return null

                                csvBatchCache.add(csvRecord)
                                if(csvBatchCache.size == BATCH_SIZE){
                                    val counts = processBatch(csvBatchCache, successCount, failedCount, modifiedBy, csvPrinter)
                                    successCount = counts.first
                                    failedCount = counts.second
                                    updateProgress(successCount, failedCount, startTimeStamp, fileId)
                                    csvBatchCache.clear()
                                }
                            }


                            // Process Remaining
                            if(csvBatchCache.isNotEmpty()){
                                val counts = processBatch(csvBatchCache, successCount, failedCount, modifiedBy, csvPrinter)
                                successCount = counts.first
                                failedCount = counts.second
                                updateProgress(successCount, failedCount, startTimeStamp, fileId)
                                csvBatchCache.clear()
                            }
                        }
                    }
                }
            }

            // Records to be deleted
            val pidsToDelete = pidMasterRepository.findByIsProcessed(false)
            if(pidsToDelete.isNotEmpty()){
                pidMasterRepository.deleteUnprocessed()
            }

            return ImportExecutionResponse(
                FileUploadStatus.Completed,
                successCount,
                failedCount,
                startTimeStamp,
                Duration.between(startTimeStamp, LocalDateTime.now()).toMillis(),
                FileUploadStatus.Failed.name
            )
        }else {
            return ImportExecutionResponse(
                FileUploadStatus.Failed,
                successCount,
                failedCount,
                startTimeStamp,
                Duration.between(startTimeStamp, LocalDateTime.now()).toMillis(),
                FileUploadStatus.Failed.name
            )
        }
    }

    private fun preLoadBatchData(batch: Set<CSVRecord>){
        val pids = batch.map { it.get(PIDMasterHeader.PID) }.mapNotNull { it }
        pidRecords = pidMasterRepository.findByProductIds(pids).associateBy { it.productId }.toMutableMap()
    }

    private fun updateProgress(successCount: Int, failedCount: Int, startTime: LocalDateTime, fileId: String){
        val totalCount = successCount + failedCount
        fileUploadLogRepository.updateProgressStatus(
            fileId = fileId,
            progressStatus = FileUploadStatus.InProgress,
            successCount = successCount,
            failedCount = failedCount,
            executionTime = Duration.between(startTime, LocalDateTime.now()).toMillis()
        )
        logger.info("$totalCount Record processed, successCount: $successCount failedCount: $failedCount")
    }

    private fun processBatch(
        batch: Set<CSVRecord>,
        successCnt: Int,
        failCount: Int,
        modifiedBy: String,
        csvPrinter: CSVPrinter
    ): Pair<Int, Int>{
        preLoadBatchData(batch)

        var failedCount = failCount
        var successCount = successCnt
        batch.forEach{ csvRecord ->
            val isNewRecord = pidRecords[csvRecord.get(PIDMasterHeader.PID)] == null
            try {
                validateRecord(csvRecord)
                processRecord(csvRecord, modifiedBy, csvPrinter)
                successCount++

            }catch (e: Exception){
                failedCount ++
                if(isNewRecord) {
                    updateExecutionSummary(
                        csvPrinter, csvRecord,
                        ExecutionStatus.FAILED,
                        "Warning: " + e.message + " # " + (e.cause?.let { it.toString() + (it.cause ?: "") } ?: "")
                    )
                    logger.info("New Record failed: Cause: " + e.formatMessage())
                }else{
                    val pidMaster = pidRecords[csvRecord.get(PIDMasterHeader.PID)]
                    pidBatchCache.add(pidMaster!!.copy(isProcessed = true))
                    updateExecutionSummary(
                        csvPrinter, csvRecord,
                        ExecutionStatus.FAILED,
                        "Warning: Record Skipped: " + e.message + " # " + (e.cause?.let { it.toString() + (it.cause ?: "") } ?: "")
                    )
                    logger.info("Record Update validation Failed: Cause: " + e.formatMessage())
                }
            }
        }

        pidMasterRepository.saveAll(pidBatchCache)
        pidMasterRepository.flush()
        pidBatchCache.clear()

        csvPrinter.flush()
        pidRecords.clear()
        return Pair(successCount, failedCount)
    }

    private fun processRecord(csvRecord: CSVRecord, modifiedBy: String, csvPrinter: CSVPrinter): Boolean{
        val productId = csvRecord.get(PIDMasterHeader.PID)
        val productDescription = csvRecord.get(PIDMasterHeader.PIDDescription)
        val productBucket = csvRecord.get(PIDMasterHeader.PIDBucket)

        val pidMaster = pidRecords[productId]
        if(pidMaster == null) {
            processNewRecord(productId, productDescription, productBucket, modifiedBy, csvPrinter, csvRecord)
            return true
        }else{
            if(pidMaster.productBucket.equals(productBucket) &&
                pidMaster.productDescription.equals(productDescription)){
                processDuplicateRecord(pidMaster, csvPrinter, csvRecord)
            }else{
                processUpdateRecord(pidMaster, productDescription, productBucket, modifiedBy, csvPrinter, csvRecord)
            }
        }
        return false
    }

    private fun processUpdateRecord(pidMaster: PIDMaster, productDescription: String, productBucket: String,
                                    modifiedBy: String, csvPrinter: CSVPrinter, csvRecord: CSVRecord){
        val record = pidMaster.copy(
            productDescription = productDescription,
            productBucket = productBucket,
            isProcessed = true,
            updatedBy = modifiedBy
        )

        pidBatchCache.remove(record)
        pidBatchCache.add(record)
        pidRecords[record.productId] = record

        val changes = getChanges(pidMaster, productDescription, productBucket)
        updateExecutionSummary(
            csvPrinter,
            csvRecord,
            ExecutionStatus.SUCCESS,
            "Record Updated, $changes Timestamp: ${LocalDateTime.now()}"
        )
    }

    private fun processDuplicateRecord(pidMaster: PIDMaster, csvPrinter: CSVPrinter, csvRecord: CSVRecord){
        pidBatchCache.add(pidMaster.copy(isProcessed = true))
        updateExecutionSummary(
            csvPrinter,
            csvRecord,
            ExecutionStatus.SKIPPED,
            "Record Unchanged, Timestamp: ${LocalDateTime.now()}"
        )
    }

    private fun processNewRecord(productId: String, productDescription: String, productBucket: String,
                                 modifiedBy: String, csvPrinter: CSVPrinter, csvRecord: CSVRecord){
        val pidRecord = PIDMaster(
            productId = productId,
            productDescription = productDescription,
            productBucket = productBucket,
            isProcessed = true,
            createdBy = modifiedBy,
            updatedBy = modifiedBy
        )
        pidBatchCache.add(pidRecord)
        pidRecords[productId] = pidRecord
        updateExecutionSummary(
            csvPrinter,
            csvRecord,
            ExecutionStatus.SUCCESS,
            "New Record Added, Timestamp: ${LocalDateTime.now()}"
        )
    }

    private fun updateExecutionSummary(
        csvPrinter: CSVPrinter,
        csvRecord: CSVRecord,
        executionStatus: ExecutionStatus,
        executionSummary: String
    ){
        csvPrinter.printRecord(
            *csvRecord.map { CsvUtils.escapeAndSanitizeCsvField(it) }.toList().toTypedArray(),
            CsvUtils.escapeAndSanitizeCsvField(executionStatus.value),
            CsvUtils.escapeAndSanitizeCsvField(executionSummary)
        )
    }

    private fun getChanges(
        pidMaster: PIDMaster,
        productDescription: String,
        productBucket: String
    ): String {
        var changes = "FIELDS CHANGED: "
        if(!pidMaster.productDescription.equals(productDescription)){
            changes += "Product Description: ${pidMaster.productDescription} --> $productDescription, "
        }
        if(!pidMaster.productBucket.equals(productBucket)){
            changes += "Product Bucket: ${pidMaster.productBucket} --> $productBucket, "
        }
        return changes
    }

    private fun validateUpdateImport(
        importFile: File, summaryFile: File
    ): Boolean{
        val existingPID = assetServiceClassRepository.findUniquePID().filter { it.trim().isNotBlank()}
        val uploadedPID = mutableSetOf<String>()

        var isHeader = true;
        var headerLine = ""

        importFile.bufferedReader().use { inBufferedReader ->
            if (isHeader) {
                headerLine = inBufferedReader.readLine() + ",ExecutionStatus,ExecutionSummary"
                isHeader = false;
            }
            CSVParser(
                inBufferedReader, CSVFormat.Builder.create().setHeader(PIDMasterHeader::class.java).build()
            ).use { csvParser ->
                for (csvRecord in csvParser) {
                    uploadedPID.add(csvRecord.get(PIDMasterHeader.PID))
                }
            }
        }
        val diffPID = existingPID.subtract(uploadedPID)
        if(diffPID.isNotEmpty()){
            logger.info("CSV File contains all the Product IDs available in Customer Map")
            summaryFile.bufferedWriter().use { outBufferedWriter ->
                outBufferedWriter.write(headerLine + System.lineSeparator())
                outBufferedWriter.write("$emptyLine,Fail,\"Missing Product IDs: [${diffPID.joinToString("; ")}]; Timestamp: ${LocalDateTime.now()}\"")
            }
            return false
        }
        return true
    }

    private fun validateRecord(csvRecord: CSVRecord): Boolean {
        val errorMessage = StringBuilder()
        try {
            errorMessage.append(listOf(
                csvRecord.get(PIDMasterHeader.PID).validate(
                    fieldName = "PID",
                    mandatory = true,
                    maxLen = ImportFieldValidation.ProductIdValidation.maxLength,
                    minLen = ImportFieldValidation.ProductIdValidation.minLength
                ),
                csvRecord.get(PIDMasterHeader.PIDDescription).validate(
                    fieldName = "PID Description",
                    mandatory = true,
                    minLen = 3,
                    maxLen = 132
                ),
                csvRecord.get(PIDMasterHeader.PIDBucket).validate(
                    fieldName = "PID Bucket",
                    mandatory = true,
                    minLen = 2,
                    maxLen = 25
                )
            ).filter { it.message.isNotEmpty() }.joinToString { it.message })
        }catch (e: Exception) {
            throw RecordValidationFailedException(" # Record validation failed. " + errorMessage + e.formatMessage())
        }
        if (errorMessage.isNotBlank()) {
            throw RecordValidationFailedException(errorMessage.toString())
        }
        return true
    }
}