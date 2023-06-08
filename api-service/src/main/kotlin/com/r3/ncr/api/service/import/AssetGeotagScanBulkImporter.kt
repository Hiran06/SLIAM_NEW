package com.r3.ncr.api.service.import

import com.r3.ncr.api.dto.ImportExecutionResponse
import com.r3.ncr.api.enums.FileUploadStatus
import com.r3.ncr.api.exception.RecordValidationFailedException
import com.r3.ncr.api.extensions.formatMessage
import com.r3.ncr.api.extensions.toLocalDateTime
import com.r3.ncr.api.model.Site
import com.r3.ncr.api.repository.AssetRepository
import com.r3.ncr.api.repository.SiteRepository
import com.r3.ncr.api.service.AssetAuditService
import com.r3.ncr.api.service.import.AssetGeotagScanBulkImporter.AssetGeoTagScanHeader.*
import com.r3.ncr.api.service.import.data.AssetRecord
import com.r3.ncr.api.service.support.CachingService
import org.apache.commons.csv.CSVFormat
import org.apache.commons.csv.CSVParser
import org.apache.commons.csv.CSVPrinter
import org.slf4j.Logger
import org.slf4j.LoggerFactory
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.stereotype.Component
import java.io.File
import java.time.Duration
import java.time.LocalDateTime


@Component
class AssetGeotagScanBulkImporter(
    private val assetRepository: AssetRepository,
    private val siteRepository: SiteRepository,
    private val assetAuditService: AssetAuditService,
    private val cachingService: CachingService
) : BaseBulkImporter() {
    private val logger: Logger = LoggerFactory.getLogger(this::class.java)

    private enum class AssetGeoTagScanHeader {
        SrNbr, TaskNbr, ActualEndDate, ActualStartDate, CustomerSiteNbr, AssetSerialNbr, AssetProductId,
        ScannedLatitude, ScannedLongitude, Accuracy, CustomerName, CustomerNbr,
        SvcAddressLine1, SvcAddressLine2, SvcCityName, SvcPostalCode, SvcCountryCode, SvcCountyName, SvcStateName, CoverageCode
    }

    override fun processImportFile(
        modifiedBy: String,
        importFile: File,
        summaryFile: File,
        fileId: String
    ): ImportExecutionResponse {
        var successCount = 0
        var failedCount = 0
        val startTimeStamp = LocalDateTime.now()

        importFile.bufferedReader().use { inBufferedReader ->
            summaryFile.bufferedWriter().use { outBufferedWriter ->
                prepareSummaryHeader(inBufferedReader, outBufferedWriter, 1) //To Skip Source Headers & write

                CSVParser(
                    inBufferedReader,
                    CSVFormat.Builder.create().setHeader(AssetGeoTagScanHeader::class.java).build()
                ).use { csvParser ->
                    CSVPrinter(outBufferedWriter, CSVFormat.Builder.create().build()).use { csvPrinter ->

                        for (csvRecord in csvParser) {
                            var executionStatus = false
                            var executionSummary = "N/A"
                            try {
                                val scanTimeStamp = csvRecord.get(ActualEndDate).toLocalDateTime(arrayOf("dd/MM/yy"))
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
                                    customerNbr = customerNbr
                                )

                                if (validateRecord(assetRecord)) {
                                    val asset = assetRepository.findByProductIdAndSerialNbr(productId, serialNbr)
                                        ?: throw DataIntegrityViolationException("Asset[ProductId: $productId, SerialNbr: $serialNbr] does not exist")

                                    if (asset.lastScannedTimeStamp != null && asset.lastScannedTimeStamp.isAfter(
                                            scanTimeStamp.toLocalDate()
                                        )
                                    ) {
                                        throw DataIntegrityViolationException("Asset[Last Scanned TimeStamp > Current Scan TimeStamp]")
                                    }

                                    assetAuditService.performScannedLocationAudit(
                                        asset.id!!,
                                        assetRecord.scanLatitude!!,
                                        assetRecord.scanLongitude!!
                                    )
                                    assetRepository.updateLastScannedTimeStamp(asset.id, scanTimeStamp.toLocalDate())

                                    executionStatus = true
                                    successCount++
                                } else {
                                    failedCount++
                                }
                            } catch (e: Exception) {
                                failedCount++
                                executionSummary = "Cause: " + e.message + " # " + e.cause + e.cause?.cause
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

        cachingService.purgeAllCache()

        return ImportExecutionResponse(
            FileUploadStatus.Completed,
            successCount,
            failedCount,
            startTimeStamp,
            Duration.between(startTimeStamp, LocalDateTime.now()).toMillis(),
            FileUploadStatus.Completed.name
        )
    }

    private fun updateAssetSiteGeoTagIfNotExists(site: Site, scanLatitude: String, scanLongitude: String) {
        if (site.latitude.isNullOrBlank() || site.longitude.isNullOrBlank()) {
            siteRepository.saveAndFlush(
                site.copy(
                    latitude = scanLatitude,
                    longitude = scanLongitude
                )
            )
        }
    }

    private fun validateRecord(assetRecord: AssetRecord): Boolean {
        val errorMessage = StringBuilder()
        try {
            if (assetRecord.serialNbr.isNullOrEmpty()) {
                errorMessage.append(" # Serial Nbr field can't be left blank")
            }

            if (assetRecord.productId.isNullOrEmpty()) {
                errorMessage.append(" # ProductId field can't be left blank")
            }

            if (assetRecord.scanLatitude.isNullOrBlank()) {
                errorMessage.append(" # ScanLatitude field can not be left blank")
            }

            if (assetRecord.siteNbr.isNullOrBlank()) {
                errorMessage.append(" # SiteNbr field can not be left blank")
            }

            if (assetRecord.customerNbr.isNullOrBlank()) {
                errorMessage.append(" # CustomerNbr field can not be left blank")
            }

            if (assetRecord.scanLongitude.isNullOrBlank()) {
                errorMessage.append(" # ScanLongitude field can not be left blank")
            }

        } catch (e: Exception) {
            throw RecordValidationFailedException(" # Record validation failed")
        }

        if (errorMessage.isNotBlank()) {
            throw RecordValidationFailedException(errorMessage.toString())
        }
        return true
    }


}