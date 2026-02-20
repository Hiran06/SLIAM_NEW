package com.r3.ncr.api.service.import

import com.r3.ncr.api.dto.ImportExecutionResponse
import com.r3.ncr.api.enums.FileUploadStatus
import com.r3.ncr.api.exception.RecordValidationFailedException
import com.r3.ncr.api.extensions.formatMessage
import com.r3.ncr.api.extensions.validate
import com.r3.ncr.api.model.ServiceType
import com.r3.ncr.api.repository.AssetClassServiceMapRepository
import com.r3.ncr.api.repository.FileUploadLogRepository
import com.r3.ncr.api.repository.ServiceTypeRepository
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
class ServiceTypeBulkImporter(
    private val serviceTypeRepository: ServiceTypeRepository,
    private val fileUploadLogRepository: FileUploadLogRepository,
    private val assetServiceClassRepository: AssetClassServiceMapRepository
): BaseBulkImporter() {
    private val logger: Logger = LoggerFactory.getLogger(this::class.java)
    private val emptyLine = ",,"

    private val BATCH_SIZE = 500
    private var sidRecords =  mutableMapOf<String?, ServiceType>()
    private var sidBatchCache = mutableSetOf<ServiceType>()

    @Value("\${uploads-dir}")
    private val uploadDir = "uploads"

    private enum class ServiceTypeHeader {
        ServiceID, ServiceDescription, ServiceCategory
    }

    private enum class ExecutionStatus(val value: String) {
        SUCCESS("Success"),
        FAILED("Fail"),
        SKIPPED("Skipped")
    }

    override fun processImportFile(
        modifiedBy: String,
        importFile: File,
        summaryFile: File,
        fileId: String,
        isFullUpload: Boolean
    ): ImportExecutionResponse? {
        val recordCount = serviceTypeRepository.count()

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
        val sidCache = mutableSetOf<String>()
        val sidList = mutableListOf<ServiceType>()

        validateImportFileLocation(uploadDir, importFile)

        importFile.bufferedReader().use { inBufferedReader ->
            summaryFile.bufferedWriter().use { outBufferedWriter ->
                prepareSummaryHeader(inBufferedReader, outBufferedWriter, 1) //To Skip Source Headers & write

                CSVParser(
                    inBufferedReader,
                    CSVFormat.Builder.create()
                        .setHeader(ServiceTypeHeader::class.java).build()
                ).use { csvParser ->
                    CSVPrinter(outBufferedWriter, CSVFormat.Builder.create().build()).use { csvPrinter ->
                        for (csvRecord in csvParser) {
                            // Terminate processing if data reset is requested
                            if(isResetRequested) return null

                            var executionStatus = ExecutionStatus.FAILED
                            var executionSummary = "N/A"

                            try {
                                val serviceId = csvRecord.get(ServiceTypeHeader.ServiceID)
                                val serviceCategory = csvRecord.get(ServiceTypeHeader.ServiceCategory)
                                val serviceDescription = csvRecord.get(ServiceTypeHeader.ServiceDescription)

                                if (validateRecord(csvRecord)) {

                                    if (!(sidCache.contains(serviceId))) {
                                        sidCache.add(serviceId)
                                        sidList.add(
                                            ServiceType(
                                                serviceNbr = serviceId,
                                                serviceType = serviceCategory,
                                                serviceDescription = serviceDescription,
                                                createdBy = modifiedBy,
                                                updatedBy = modifiedBy
                                            )
                                        )
                                        if(sidList.size == BATCH_SIZE) {
                                            serviceTypeRepository.saveAll(sidList)
                                            serviceTypeRepository.flush()
                                            sidList.clear()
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
                                    logger.info("$totalCount Records processed successCount: $successCount failedCount: $failedCount")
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
                        if(sidList.isNotEmpty()) {
                            serviceTypeRepository.saveAll(sidList)
                            serviceTypeRepository.flush()
                            sidList.clear()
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
            serviceTypeRepository.updateProcessedStatus(false)

            importFile.bufferedReader().use { inBufferedReader ->
                summaryFile.bufferedWriter().use { outBufferedWriter ->
                    prepareSummaryHeader(inBufferedReader, outBufferedWriter, 1) //To Skip Source Headers & write

                    CSVParser(
                        inBufferedReader,
                        CSVFormat.Builder.create()
                            .setHeader(ServiceTypeHeader::class.java).build()
                    ).use { csvParser ->
                        CSVPrinter(outBufferedWriter, CSVFormat.Builder.create().build()).use { csvPrinter ->
                            for (csvRecord in csvParser) {
                                // Terminate processing if data reset is requested
                                if (isResetRequested) return null

                                csvBatchCache.add(csvRecord)
                                if (csvBatchCache.size == BATCH_SIZE) {
                                    val counts =
                                        processBatch(csvBatchCache, successCount, failedCount, modifiedBy, csvPrinter)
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
            val serviceTypesToDelete = serviceTypeRepository.findByIsProcessed(false)
            if(serviceTypesToDelete.isNotEmpty()){
                serviceTypeRepository.deleteUnprocessed()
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
        val sids = batch.map { it.get(ServiceTypeHeader.ServiceID) }.mapNotNull { it }
        sidRecords = serviceTypeRepository.findByServiceNbrs(sids).associateBy { it.serviceNbr }.toMutableMap()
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
            val isNewRecord = sidRecords[csvRecord.get(ServiceTypeHeader.ServiceID)] == null
            try {
                validateRecord(csvRecord)
                processRecord(csvRecord, modifiedBy, csvPrinter)
                successCount++

            }catch (e: Exception) {
                failedCount ++
                if(isNewRecord) {
                    updateExecutionSummary(
                        csvPrinter, csvRecord,
                        ExecutionStatus.FAILED,
                        "Warning: " + e.message + " # " + (e.cause?.let { it.toString() + (it.cause ?: "") } ?: "")
                    )
                    logger.info("New Record failed: Cause: " + e.formatMessage())
                }else{
                    val serviceId = sidRecords[csvRecord.get(ServiceTypeHeader.ServiceID)]
                    sidBatchCache.add(serviceId!!.copy(isProcessed = true))
                    updateExecutionSummary(
                        csvPrinter, csvRecord,
                        ExecutionStatus.FAILED,
                        "Warning: Record Skipped: " + e.message + " # " + (e.cause?.let { it.toString() + (it.cause ?: "") } ?: "")
                    )
                    logger.info("Record Update validation Failed: Cause: " + e.formatMessage())
                }
            }
        }
        serviceTypeRepository.saveAll(sidBatchCache)
        serviceTypeRepository.flush()
        sidBatchCache.clear()

        csvPrinter.flush()
        sidRecords.clear()
        return Pair(successCount, failedCount)
    }

    private fun processRecord(csvRecord: CSVRecord, modifiedBy: String, csvPrinter: CSVPrinter): Boolean{
        val serviceId = csvRecord.get(ServiceTypeHeader.ServiceID)
        val serviceDescription = csvRecord.get(ServiceTypeHeader.ServiceDescription)
        val serviceCategory = csvRecord.get(ServiceTypeHeader.ServiceCategory)

        val serviceType = sidRecords[serviceId]
        if(serviceType == null) {
            processNewRecord(serviceId, serviceDescription, serviceCategory, modifiedBy, csvPrinter, csvRecord)
            return true
        }else{
            if(serviceType.serviceType.equals(serviceCategory) &&
                serviceType.serviceDescription.equals(serviceDescription)){
                processDuplicateRecord(serviceType, csvPrinter, csvRecord)
            }else{
                processUpdateRecord(serviceType, serviceDescription, serviceCategory, modifiedBy, csvPrinter, csvRecord)
            }
        }
        return false
    }

    private fun processNewRecord(serviceId: String, serviceDescription: String, serviceCategory: String,
                                 modifiedBy: String, csvPrinter: CSVPrinter, csvRecord: CSVRecord){

        val record = ServiceType(
            serviceNbr = serviceId,
            serviceDescription = serviceDescription,
            serviceType = serviceCategory,
            isProcessed = true,
            createdBy = modifiedBy,
            updatedBy = modifiedBy
        )
        sidBatchCache.add(record)
        sidRecords[serviceId] = record
        updateExecutionSummary(
            csvPrinter,
            csvRecord,
            ExecutionStatus.SUCCESS,
            "New Record Added, Timestamp: ${LocalDateTime.now()}"
        )
    }

    private fun processUpdateRecord(serviceType: ServiceType, serviceDescription: String, serviceCategory: String,
                                    modifiedBy: String, csvPrinter: CSVPrinter, csvRecord: CSVRecord){
        val record = serviceType.copy(
            serviceDescription = serviceDescription,
            serviceType = serviceCategory,
            isProcessed = true,
            updatedBy = modifiedBy
        )
        sidBatchCache.remove(record)
        sidBatchCache.add(record)
        sidRecords[record.serviceNbr] = record

        val changes = getChanges(serviceType, serviceDescription, serviceCategory)
        updateExecutionSummary(
            csvPrinter,
            csvRecord,
            ExecutionStatus.SUCCESS,
            "Record Updated, $changes Timestamp: ${LocalDateTime.now()}"
        )
    }

    private fun processDuplicateRecord(serviceType: ServiceType, csvPrinter: CSVPrinter, csvRecord: CSVRecord){
        sidBatchCache.add(serviceType.copy(isProcessed = true))
        updateExecutionSummary(
            csvPrinter,
            csvRecord,
            ExecutionStatus.SKIPPED,
            "Record Unchanged, Timestamp: ${LocalDateTime.now()}"
        )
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
        serviceType: ServiceType,
        serviceDescription: String,
        serviceCategory: String
    ): String {
        var changes = "FIELDS CHANGED: "
        if(!serviceType.serviceDescription.equals(serviceDescription)){
            changes += "Service Description: ${serviceType.serviceDescription} --> $serviceDescription, "
        }
        if(!serviceType.serviceType.equals(serviceCategory)){
            changes += "Service Category: ${serviceType.serviceType} --> $serviceCategory, "
        }
        return changes
    }

    private fun validateUpdateImport(
        importFile: File, summaryFile: File
    ): Boolean{
        val existingServices = assetServiceClassRepository.findUniqueServices()
        val uploadedServices = mutableSetOf<String>()

        var isHeader = true;
        var headerLine = ""

        importFile.bufferedReader().use { inBufferedReader ->
            if (isHeader) {
                headerLine = inBufferedReader.readLine() + ",ExecutionStatus,ExecutionSummary"
                isHeader = false;
            }
            CSVParser(
                inBufferedReader, CSVFormat.Builder.create().setHeader(ServiceTypeHeader::class.java).build()
            ).use { csvParser ->
                for (csvRecord in csvParser) {
                    uploadedServices.add(csvRecord.get(ServiceTypeHeader.ServiceID))
                }
            }
        }
        val diffServices = existingServices.subtract(uploadedServices)
        if(diffServices.isNotEmpty()){
            logger.info("CSV File contains all the Service IDs available in Customer Map")
            summaryFile.bufferedWriter().use { outBufferedWriter ->
                outBufferedWriter.write(headerLine + System.lineSeparator())
                outBufferedWriter.write("$emptyLine,Fail,\"Missing Service IDs: [${diffServices.joinToString("; ")}]; Timestamp: ${LocalDateTime.now()}\"")
            }
            return false
        }
        return true
    }

    private fun validateRecord(csvRecord: CSVRecord): Boolean {
        val errorMessage = StringBuilder()
        try {
            errorMessage.append(listOf(
                csvRecord.get(ServiceTypeHeader.ServiceID).validate(
                    fieldName = "ServiceID",
                    mandatory = true,
                    maxLen = ImportFieldValidation.ServiceNbrValidation.maxLength,
                    minLen = ImportFieldValidation.ServiceNbrValidation.minLength
                ),
                csvRecord.get(ServiceTypeHeader.ServiceCategory).validate(
                    fieldName = "ServiceCategory",
                    mandatory = true,
                    maxLen = ImportFieldValidation.ServiceCategoryValidation.maxLength
                ),
                csvRecord.get(ServiceTypeHeader.ServiceDescription).validate(
                    fieldName = "ServiceDescription",
                    mandatory = true,
                    maxLen = ImportFieldValidation.ServiceDescriptionValidation.maxLength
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