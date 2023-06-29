package com.r3.ncr.api.service.import

import com.r3.ncr.api.dto.ImportExecutionResponse
import com.r3.ncr.api.enums.FileUploadStatus
import com.r3.ncr.api.exception.RecordValidationFailedException
import com.r3.ncr.api.extensions.ValidationRule
import com.r3.ncr.api.extensions.formatMessage
import com.r3.ncr.api.extensions.validate
import com.r3.ncr.api.model.AssetClassServiceMap
import com.r3.ncr.api.repository.AssetClassServiceMapRepository
import com.r3.ncr.api.repository.AssetRepository
import com.r3.ncr.api.repository.CustomerRepository
import com.r3.ncr.api.service.import.AssetClassServiceMapBulkImporter.AssetClassServiceMapHeader.*
import com.r3.ncr.api.service.import.ImportFieldValidation.*
import org.apache.commons.csv.CSVFormat
import org.apache.commons.csv.CSVParser
import org.apache.commons.csv.CSVPrinter
import org.apache.commons.csv.CSVRecord
import org.slf4j.Logger
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Component
import java.io.File
import java.time.Duration
import java.time.LocalDateTime


@Component
class AssetClassServiceMapBulkImporter(
    private val assetRepository: AssetRepository,
    private val customerRepository: CustomerRepository,
    private val assetClassServiceMapRepository: AssetClassServiceMapRepository
) : BaseBulkImporter() {
    private val logger: Logger = LoggerFactory.getLogger(this::class.java)

    private enum class AssetClassServiceMapHeader {
        AssetClass, ServiceID, ServiceDescription, AnnualRate, Coverage, CustomerNbr
    }

    override fun processImportFile(
        modifiedBy: String, importFile: File, summaryFile: File, fileId: String
    ): ImportExecutionResponse {
        var successCount = 0
        var failedCount = 0
        val startTimeStamp = LocalDateTime.now()

        importFile.bufferedReader().use { inBufferedReader ->
            summaryFile.bufferedWriter().use { outBufferedWriter ->
                prepareSummaryHeader(inBufferedReader, outBufferedWriter, 1) //To Skip Source Headers & write

                CSVParser(
                    inBufferedReader,
                    CSVFormat.Builder.create().setHeader(AssetClassServiceMapHeader::class.java).build()
                ).use { csvParser ->
                    CSVPrinter(outBufferedWriter, CSVFormat.Builder.create().build()).use { csvPrinter ->

                        for (csvRecord in csvParser) {
                            var executionStatus = false
                            var executionSummary = "N/A"
                            try {
                                val assetClass = csvRecord.get(AssetClass)
                                val serviceID = csvRecord.get(ServiceID)
                                val serviceDesc = csvRecord.get(ServiceDescription)
                                val annualRate = csvRecord.get(AnnualRate)
                                val coverage = csvRecord.get(Coverage)
                                val customerNbr = csvRecord.get(CustomerNbr)

                                if (validateRecord(csvRecord)) {
                                    var assetClassServiceMap =
                                        assetClassServiceMapRepository.findByCustomerNbrAndAssetClassAndServiceId(
                                            customerNbr, assetClass, serviceID
                                        )
                                    if (assetClassServiceMap == null) {
                                        assetClassServiceMap = AssetClassServiceMap(
                                            customerNbr = customerNbr,
                                            assetClass = assetClass,
                                            serviceId = serviceID,
                                            serviceDescription = serviceDesc,
                                            annualRate = annualRate,
                                            coverage = coverage,
                                            createdBy = modifiedBy,
                                            createdAt = LocalDateTime.now(),
                                            updatedAt = LocalDateTime.now(),
                                            updatedBy = modifiedBy
                                        )
                                        assetClassServiceMapRepository.save(assetClassServiceMap)
                                    }
                                    executionStatus = true
                                    successCount++
                                } else {
                                    failedCount++
                                }
                            } catch (e: Exception) {
                                failedCount++
                                executionSummary =
                                    "Cause: " + e.message + " # " + (e.cause?.let { it.toString() + (it.cause ?: "") }
                                        ?: "")
                                logger.info("Record failed: Cause: " + e.formatMessage())
                            }

                            csvPrinter.printRecord(
                                *csvRecord.toList().toTypedArray(),
                                (if (executionStatus) "Success" else "Fail"),
                                executionSummary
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

    private fun validateRecord(csvRecord: CSVRecord): Boolean {
        val errorMessage = StringBuilder()
        try {
            errorMessage.append(listOf(
                csvRecord.get(AssetClass).validate(
                    fieldName = "Class", mandatory = true, maxLen = 10
                ), csvRecord.get(ServiceID).validate(
                    fieldName = "ServiceID",
                    mandatory = true,
                    maxLen = ServiceNbrValidation.maxLength,
                    minLen = ServiceNbrValidation.minLength
                ), csvRecord.get(ServiceDescription).validate(
                    fieldName = "ServiceDescription", mandatory = true, maxLen = 100
                ), csvRecord.get(CustomerNbr).validate(
                    fieldName = "Customer Nbr",
                    mandatory = true,
                    maxLen = CustomerNbrValidation.maxLength,
                    minLen = CustomerNbrValidation.minLength,
                    rules = CustomerNbrValidation.rules
                ), csvRecord.get(Coverage).validate(
                    fieldName = "Coverage", mandatory = false, maxLen = 15
                )
            ).filter { it.message.isNotEmpty() }.joinToString { it.message })
            customerRepository.findByCustomerNbr(csvRecord.get(CustomerNbr))
                ?: errorMessage.append("Customer doesn't exist")
        } catch (e: Exception) {
            throw RecordValidationFailedException(" # Record validation failed. " + errorMessage + e.formatMessage())
        }
        if (errorMessage.isNotBlank()) {
            throw RecordValidationFailedException(errorMessage.toString())
        }
        return true
    }
}