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

@Component
class PIDMasterBulkImporter(
    private val pidMasterRepository: PIDMasterRepository,
    private val fileUploadLogRepository: FileUploadLogRepository,
    private val assetServiceClassRepository: AssetClassServiceMapRepository
): BaseBulkImporter() {
    private val logger: Logger = LoggerFactory.getLogger(this::class.java)
    private val emptyLine = ",,";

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
        val batchSize = 500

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
                                        if(pidList.size == batchSize) {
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
                                if (totalCount % 500 == 0) {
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
                        if(pidList.size > 0) {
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

                                var executionStatus = ExecutionStatus.FAILED
                                var executionSummary = "N/A"
                                var isNewRecord = false
                                var pidMaster: PIDMaster? = null

                                try {
                                    val productId = csvRecord.get(PIDMasterHeader.PID)
                                    val productDescription = csvRecord.get(PIDMasterHeader.PIDDescription)
                                    val productBucket = csvRecord.get(PIDMasterHeader.PIDBucket)

                                    pidMaster = pidMasterRepository.findByProductId(productId)
                                    if(pidMaster == null) {
                                        isNewRecord = true
                                    }

                                    if (validateRecord(csvRecord)) {
                                        // New Record
                                        if (pidMaster == null) {
                                            pidMasterRepository.save(
                                                PIDMaster(
                                                    productId = productId,
                                                    productDescription = productDescription,
                                                    productBucket = productBucket,
                                                    isProcessed = true,
                                                    createdBy = modifiedBy,
                                                    updatedBy = modifiedBy
                                                )
                                            )

                                            executionSummary = "New Record Added, Timestamp: ${LocalDateTime.now()}"
                                            executionStatus = ExecutionStatus.SUCCESS
                                        }else{
                                            // Duplicate Record
                                            if(pidMaster.productBucket.equals(productBucket) &&
                                                pidMaster.productDescription.equals(productDescription)){
                                                executionSummary = "Record Unchanged, Timestamp: ${LocalDateTime.now()}"
                                                executionStatus = ExecutionStatus.SKIPPED

                                                pidMasterRepository.save(
                                                    pidMaster.copy(isProcessed = true)
                                                )
                                            }
                                            // Updated Record
                                            else
                                            {
                                                pidMasterRepository.save(
                                                    pidMaster.copy(
                                                        productDescription = productDescription,
                                                        productBucket = productBucket,
                                                        isProcessed = true,
                                                        updatedBy = modifiedBy
                                                    )
                                                )

                                                val changes = getChanges(pidMaster, productDescription, productBucket)
                                                executionSummary = "Record Updated, $changes Timestamp: ${LocalDateTime.now()}"
                                                executionStatus = ExecutionStatus.SUCCESS
                                            }
                                        }
                                        successCount++
                                    }

                                    val totalCount = successCount + failedCount
                                    if (totalCount > 0 && totalCount % 200 == 0) {
                                        fileUploadLogRepository.updateProgressStatus(
                                            fileId = fileId,
                                            progressStatus = FileUploadStatus.InProgress,
                                            successCount = successCount,
                                            failedCount = failedCount,
                                            executionTime = Duration.between(startTimeStamp, LocalDateTime.now()).toMillis()
                                        )
                                        logger.info("$totalCount Record processed successCount: $successCount failedCount: $failedCount")
                                    }
                                }
                                catch (e: Exception){
                                    failedCount ++
                                    executionStatus = ExecutionStatus.FAILED
                                    if(isNewRecord) {
                                        executionSummary =
                                            "Warning: " + e.message + " # " + (e.cause?.let {
                                                it.toString() + (it.cause ?: "")
                                            }
                                                ?: "")
                                        logger.info("Record failed: Cause: " + e.formatMessage())
                                    }else{
                                        pidMasterRepository.save(pidMaster!!.copy(isProcessed = true))
                                        executionSummary =
                                            "Warning: Record Skipped: " + e.message + " # " + (e.cause?.let { it.toString() + (it.cause ?: "") }
                                                ?: "")
                                        logger.info("Record validation Failed: Cause: " + e.formatMessage())
                                    }
                                }

                                csvPrinter.printRecord(
                                    *csvRecord.map { CsvUtils.escapeAndSanitizeCsvField(it) }.toList().toTypedArray(),
                                    CsvUtils.escapeAndSanitizeCsvField(executionStatus.value),
                                    CsvUtils.escapeAndSanitizeCsvField(executionSummary)
                                )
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