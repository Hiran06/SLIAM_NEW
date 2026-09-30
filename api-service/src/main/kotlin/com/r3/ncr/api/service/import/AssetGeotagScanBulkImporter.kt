package com.r3.ncr.api.service.import

import com.r3.ncr.api.dto.ImportExecutionResponse
import com.r3.ncr.api.enums.FileUploadStatus
import com.r3.ncr.api.exception.GeoTagMissingException
import com.r3.ncr.api.exception.RecordValidationFailedException
import com.r3.ncr.api.extensions.ValidationRule
import com.r3.ncr.api.extensions.formatMessage
import com.r3.ncr.api.extensions.toLocalDateTime
import com.r3.ncr.api.extensions.validate
import com.r3.ncr.api.model.Site
import com.r3.ncr.api.repository.AssetRepository
import com.r3.ncr.api.repository.FileUploadLogRepository
import com.r3.ncr.api.repository.SiteRepository
import com.r3.ncr.api.service.AssetAuditService
import com.r3.ncr.api.service.GeoTagScanProcessingStatus
import com.r3.ncr.api.service.import.AssetGeotagScanBulkImporter.AssetGeoTagScanHeader.*
import com.r3.ncr.api.service.import.ImportFieldValidation.*
import com.r3.ncr.api.service.import.data.AssetRecord
import com.r3.ncr.api.utils.CsvUtils
import org.apache.commons.csv.CSVFormat
import org.apache.commons.csv.CSVParser
import org.apache.commons.csv.CSVPrinter
import org.slf4j.Logger
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Value
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.stereotype.Component
import java.io.File
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime


@Component
class AssetGeotagScanBulkImporter(
    private val fileUploadLogRepository: FileUploadLogRepository,
    private val assetRepository: AssetRepository,
    private val siteRepository: SiteRepository,
    private val assetAuditService: AssetAuditService,
    @Value("\${asset-geo-tag-batch-size}") val assetBatchSize: Int
) : BaseBulkImporter() {
    private val logger: Logger = LoggerFactory.getLogger(this::class.java)

    private enum class AssetGeoTagScanHeader {
        SrNbr, TaskNbr, ActualEndDate, ActualStartDate, CustomerSiteNbr, AssetSerialNbr, AssetProductId,
        ScannedLatitude, ScannedLongitude, Accuracy, CustomerName, CustomerNbr,
        SvcAddressLine1, SvcAddressLine2, SvcCityName, SvcPostalCode, SvcCountryCode, SvcCountyName, SvcStateName, CoverageCode
    }

    // Assets in these states are excluded from AR Job queueing: verified by SR, or blank coordinates
    private val excludedFromAuditStatuses = setOf(
        GeoTagScanProcessingStatus.GeotagVerifiedSite,
        GeoTagScanProcessingStatus.SiteGeoTagMissing,
        GeoTagScanProcessingStatus.TaskGeoTagMissing
    )

    @Value("\${uploads-dir}")
    private val uploadDir = "uploads"

    override fun processImportFile(
        modifiedBy: String,
        importFile: File,
        summaryFile: File,
        fileId: String,
        isFullUpload: Boolean
    ): ImportExecutionResponse? {
        var successCount = 0
        var failedCount = 0
        val startTimeStamp = LocalDateTime.now()
        val assetSerialSet = hashSetOf<String>()
        val assetScanMap = mutableMapOf<LocalDate, MutableList<String>>()

        validateImportFileLocation(uploadDir, importFile)

        importFile.bufferedReader().use { inBufferedReader ->
            summaryFile.bufferedWriter().use { outBufferedWriter ->
                prepareSummaryHeader(inBufferedReader, outBufferedWriter, 1) //To Skip Source Headers & write

                CSVParser(
                    inBufferedReader,
                    CSVFormat.Builder.create().setHeader(AssetGeoTagScanHeader::class.java).build()
                ).use { csvParser ->
                    CSVPrinter(outBufferedWriter, CSVFormat.Builder.create().build()).use { csvPrinter ->

                        for (csvRecord in csvParser) {
                            if(isResetRequested){
                                assetAuditService.waitForFlushAssets()
                                return null
                            }

                            var executionStatus = false
                            var executionSummary = "N/A"
                            try {
                                val siteNbr = csvRecord.get(CustomerSiteNbr)
                                val serialNbr = csvRecord.get(AssetSerialNbr)
                                val productId = csvRecord.get(AssetProductId)
                                val scanLatitude = csvRecord.get(ScannedLatitude)
                                val scanLongitude = csvRecord.get(ScannedLongitude)
                                val customerNbr = csvRecord.get(CustomerNbr)

                                val assetRecord = AssetRecord(
                                    serialNbr = serialNbr,
                                    productId = productId,
                                    scanLatitude = scanLatitude,
                                    scanLongitude = scanLongitude,
                                    siteNbr = siteNbr,
                                    customerNbr = customerNbr,
                                    scanTimeStamp = csvRecord.get(ActualEndDate)
                                )

                                if (validateRecord(assetRecord)) {
                                    val scanTimeStamp = csvRecord.get(ActualEndDate)
                                        .toLocalDateTime(arrayOf("dd/MM/yy", "dd/MM/yyyy", "dd-MMM-yy", "dd-MMM-yyyy"))
                                        .toLocalDate()
                                    val asset = assetRepository.findByProductIdAndSerialNbr(productId, serialNbr)
                                        ?: throw DataIntegrityViolationException("Asset[ProductId: $productId, SerialNbr: $serialNbr] does not exist")

                                    if (asset.lastScannedTimeStamp != null && asset.lastScannedTimeStamp.isAfter(
                                            scanTimeStamp
                                        )
                                    ) {
                                        throw DataIntegrityViolationException("Asset[Last Scanned TimeStamp (${asset.lastScannedTimeStamp}) > Current Scan TimeStamp(${assetRecord.scanTimeStamp})]")
                                    }

                                    // Flush & Reset Batch if asset with existing serial found or batch size reached
                                    if(assetSerialSet.size >= assetBatchSize || assetSerialSet.contains(serialNbr)){
                                        logger.info("Flushing & resetting batch for existing serial number: $serialNbr")
                                        assetScanMap.forEach { (scanDate, assetIds) ->
                                            assetRepository.findIdAndItemInstanceByIds(assetIds).forEach { entry ->
                                                assetRepository.updateScannedTimeStampAndScanProcessRequired(
                                                    entry[0] as String,
                                                    entry[1] as String,
                                                    scanDate
                                                )
                                            }
                                        }
                                        assetSerialSet.clear()
                                        assetScanMap.clear()
                                    }

                                    val processingStatus = assetAuditService.performScannedLocationAudit(
                                        asset.id!!,
                                        assetRecord.scanLatitude!!,
                                        assetRecord.scanLongitude!!,
                                        modifiedBy,
                                        scanTimeStamp
                                    )
                                    if (processingStatus !in excludedFromAuditStatuses) {
                                        assetSerialSet.add(serialNbr)
                                        assetScanMap.getOrPut(scanTimeStamp) { mutableListOf() }.add(asset.id)
                                    }

                                    executionSummary = processingStatus.toString()
                                    executionStatus = true
                                    successCount++
                                } else {
                                    failedCount++
                                }

                                val totalCount = successCount + failedCount
                                if (totalCount % 20 == 0) {
                                    fileUploadLogRepository.updateProgressStatus(
                                        fileId = fileId,
                                        progressStatus = FileUploadStatus.InProgress,
                                        successCount = successCount,
                                        failedCount = failedCount,
                                        executionTime = Duration.between(startTimeStamp, LocalDateTime.now()).toMillis()
                                    )
                                    logger.info("$totalCount Record processed successCount: $successCount failedCount: $failedCount")
                                }
                            } catch (ge: GeoTagMissingException){
                                executionStatus = true
                                successCount++
                                executionSummary =
                                    "Warning: " + ge.message + " # " + (ge.cause?.let { it.toString() + (it.cause ?: "") }
                                        ?: "")
                                logger.info("Record processed with error: Cause: " + ge.formatMessage())
                            } catch (e: Exception) {
                                failedCount++
                                executionSummary =
                                    "Cause: " + e.message + " # " + (e.cause?.let { it.toString() + (it.cause ?: "") }
                                        ?: "")
                                logger.info("Record failed: Cause: " + e.formatMessage())
                            }

                            csvPrinter.printRecord(
                                *csvRecord.map { CsvUtils.escapeAndSanitizeCsvField(it) }.toList().toTypedArray(),
                                (if (executionStatus) "Success" else "Fail"),
                                CsvUtils.escapeAndSanitizeCsvField(executionSummary)
                            )
                        }
                    }
                }
            }
        }

        assetAuditService.flushAssets()
        assetAuditService.waitForFlushAssets()

        // Update remaining assets
        assetScanMap.forEach { (scanDate, assetIds) ->
            assetRepository.findIdAndItemInstanceByIds(assetIds).forEach { entry ->
                assetRepository.updateScannedTimeStampAndScanProcessRequired(
                    entry[0] as String,
                    entry[1] as String,
                    scanDate
                )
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

    private fun validateRecord(assetRecord: AssetRecord): Boolean {
        val errorMessage = StringBuilder()
        try {
            errorMessage.append(
                listOf(
                    assetRecord.scanTimeStamp.validate(
                        fieldName = "Actual End Date",
                        mandatory = true,
                        rules = listOf(ValidationRule.Date)
                    ), assetRecord.siteNbr.validate(
                        fieldName = "Site Nbr",
                        maxLen = SiteNbrValidation.maxLength,
                        minLen = SiteNbrValidation.minLength
                    ), assetRecord.productId.validate(
                        fieldName = "ProductId",
                        mandatory = true,
                        maxLen = ProductIdValidation.maxLength,
                        minLen = ProductIdValidation.minLength
                    ), assetRecord.serialNbr.validate(
                        fieldName = "Serial Nbr",
                        maxLen = SerialNbrValidation.maxLength,
                        minLen = SerialNbrValidation.minLength
                    ), assetRecord.customerNbr.validate(
                        fieldName = "Customer Nbr",
                        mandatory = true,
                        maxLen = CustomerNbrValidation.maxLength,
                        minLen = CustomerNbrValidation.minLength,
                        rules = CustomerNbrValidation.rules
                    ), assetRecord.scanLatitude.validate(
                        fieldName = "Scan Latitude",
                        maxLen = LatitudeValidation.maxLength,
                        rules = LatitudeValidation.rules
                    ), assetRecord.scanLongitude.validate(
                        fieldName = "Scan Longitude",
                        maxLen = LongitudeValidation.maxLength,
                        rules = LongitudeValidation.rules
                    )
                ).filter { it.message.isNotEmpty() }.joinToString { it.message }
            )

        } catch (e: Exception) {
            throw RecordValidationFailedException(" # Record validation failed. " + errorMessage + e.formatMessage())
        }

        if (errorMessage.isNotBlank()) {
            throw RecordValidationFailedException(errorMessage.toString())
        }
        return true
    }


}