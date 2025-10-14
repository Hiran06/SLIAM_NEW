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
                                    val serviceType = serviceTypeRepository.findByServiceNbr(serviceId)
                                    if (serviceType == null) {
                                        serviceTypeRepository.save(
                                            ServiceType(
                                                serviceNbr = serviceId,
                                                serviceType = serviceCategory,
                                                serviceDescription = serviceDescription,
                                                createdBy = modifiedBy,
                                                updatedBy = modifiedBy
                                            )
                                        )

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
                                if (totalCount % 200 == 0) {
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
                                // Terminate processing if data reset is requested
                                if(isResetRequested) return null

                                var executionStatus = ExecutionStatus.FAILED
                                var executionSummary = "N/A"
                                var isNewRecord = false
                                var serviceType: ServiceType? = null

                                try {
                                    val serviceId = csvRecord.get(ServiceTypeHeader.ServiceID)
                                    val serviceCategory = csvRecord.get(ServiceTypeHeader.ServiceCategory)
                                    val serviceDescription = csvRecord.get(ServiceTypeHeader.ServiceDescription)

                                    serviceType = serviceTypeRepository.findByServiceNbr(serviceId)
                                    if(serviceType == null) {
                                        isNewRecord = true
                                    }

                                    if (validateRecord(csvRecord)) {
                                        // New Record
                                        if (serviceType == null) {
                                            serviceTypeRepository.save(
                                                ServiceType(
                                                    serviceNbr = serviceId,
                                                    serviceType = serviceCategory,
                                                    serviceDescription = serviceDescription,
                                                    isProcessed = true,
                                                    createdBy = modifiedBy,
                                                    updatedBy = modifiedBy
                                                )
                                            )

                                            executionSummary = "New Record Added, Timestamp: ${LocalDateTime.now()}"
                                            executionStatus = ExecutionStatus.SUCCESS
                                        }else{
                                            // Duplicate Record
                                            if(serviceType.serviceType.equals(serviceCategory) &&
                                                serviceType.serviceDescription.equals(serviceDescription)){
                                                executionSummary = "Record Unchanged, Timestamp: ${LocalDateTime.now()}"
                                                executionStatus = ExecutionStatus.SKIPPED

                                                serviceTypeRepository.save(
                                                    serviceType.copy(isProcessed = true)
                                                )
                                            }
                                            // Updated Record
                                            else
                                            {
                                                serviceTypeRepository.save(
                                                    serviceType.copy(
                                                        serviceType = serviceCategory,
                                                        isProcessed = true,
                                                        updatedBy = modifiedBy
                                                    )
                                                )

                                                val changes = getUpdates(csvRecord, serviceType)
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
                                        serviceTypeRepository.save(serviceType!!.copy(isProcessed = true))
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

    private fun getUpdates(csvRecord: CSVRecord, serviceType: ServiceType): String{
        var changes = "FIELDS CHANGED: "
        if(!csvRecord.get(ServiceTypeHeader.ServiceID).equals(serviceType.serviceNbr)){
            changes+="ServiceID: ${serviceType.serviceNbr} --> ${csvRecord.get(ServiceTypeHeader.ServiceID)}; "
        }
        if(!csvRecord.get(ServiceTypeHeader.ServiceCategory).equals(serviceType.serviceType)){
            changes+="Service Category: ${serviceType.serviceType} --> ${csvRecord.get(ServiceTypeHeader.ServiceCategory)}; "
        }
        return changes;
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