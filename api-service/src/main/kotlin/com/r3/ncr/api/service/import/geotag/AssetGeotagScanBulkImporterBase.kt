package com.r3.ncr.api.service.import.geotag

import com.r3.ncr.api.exception.RecordValidationFailedException
import com.r3.ncr.api.extensions.ValidationRule
import com.r3.ncr.api.extensions.formatMessage
import com.r3.ncr.api.extensions.validate
import com.r3.ncr.api.model.Asset
import com.r3.ncr.api.service.import.BaseBulkImporter
import com.r3.ncr.api.service.import.ImportFieldValidation.*
import com.r3.ncr.api.service.import.data.AssetScanRecord
import org.apache.commons.csv.CSVRecord
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

abstract class AssetGeotagScanBulkImporterBase: BaseBulkImporter() {

    protected enum class AssetGeoTagScanHeader {
        SrNbr, TaskNbr, ActualEndDate, ActualStartDate, CustomerSiteNbr, AssetSerialNbr, AssetProductId,
        ScannedLatitude, ScannedLongitude, Accuracy, CustomerName, CustomerNbr,
        SvcAddressLine1, SvcAddressLine2, SvcCityName, SvcPostalCode, SvcCountryCode, SvcCountyName, SvcStateName, CoverageCode
    }

    enum class ExecutionStatus(val value: String) {
        SUCCESS("Record Accepted"),
        FAILED("Record Fail"),
    }

    protected fun createAssetScanRecord(csvRecord: CSVRecord): AssetScanRecord{
        val srNbr = csvRecord.get(AssetGeoTagScanHeader.SrNbr)
        val taskNbr = csvRecord.get(AssetGeoTagScanHeader.TaskNbr)
        val siteNbr = csvRecord.get(AssetGeoTagScanHeader.CustomerSiteNbr)
        val serialNbr = csvRecord.get(AssetGeoTagScanHeader.AssetSerialNbr)
        val productId = csvRecord.get(AssetGeoTagScanHeader.AssetProductId)
        val scanLatitude = csvRecord.get(AssetGeoTagScanHeader.ScannedLatitude)
        val scanLongitude = csvRecord.get(AssetGeoTagScanHeader.ScannedLongitude)
        val customerNbr = csvRecord.get(AssetGeoTagScanHeader.CustomerNbr)
        val endDate = csvRecord.get(AssetGeoTagScanHeader.ActualEndDate)
        val accuracy = csvRecord.get(AssetGeoTagScanHeader.Accuracy)
        val coverage = csvRecord.get(AssetGeoTagScanHeader.CoverageCode)

        return AssetScanRecord(
            srNbr = srNbr,
            taskNbr = taskNbr,
            siteNbr = siteNbr,
            scanLatitude = scanLatitude,
            scanLongitude = scanLongitude,
            endDate = endDate,
            serialNbr = serialNbr,
            pid = productId,
            accuracy = accuracy,
            mcn = customerNbr,
            coverageCd = coverage
        )
    }

    protected fun validateRecord(assetRecord: AssetScanRecord) {
        val errorMessage = StringBuilder()
        try {
            errorMessage.append(
                listOf(
                    assetRecord.endDate.validate(
                        fieldName = "Actual End Date",
                        mandatory = true,
                        rules = listOf(ValidationRule.Date)
                    ), assetRecord.siteNbr.validate(
                        fieldName = "Site Nbr",
                        maxLen = SiteNbrValidation.maxLength,
                        minLen = SiteNbrValidation.minLength
                    ), assetRecord.pid.validate(
                        fieldName = "ProductId",
                        mandatory = true,
                        maxLen = ProductIdValidation.maxLength,
                        minLen = ProductIdValidation.minLength
                    ), assetRecord.serialNbr.validate(
                        fieldName = "Serial Nbr",
                        maxLen = SerialNbrValidation.maxLength,
                        minLen = SerialNbrValidation.minLength
                    ), assetRecord.mcn.validate(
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
    }

    protected fun isScanGeotagWithinPrescribedGeotag(
        siteLatitude: String, siteLongitude: String, scannedLatitude: String, scannedLongitude: String, validAddressRadius: Double
    ): Boolean {
        try {
            val diffDistance = haversineDistance(
                siteLatitude.toDouble(),
                siteLongitude.toDouble(),
                scannedLatitude.toDouble(),
                scannedLongitude.toDouble()
            )
            return diffDistance <= validAddressRadius
        } catch (ne: NumberFormatException) {
            throw NumberFormatException("Invalid latitude or longitude")
        }
    }

    protected fun haversineDistance(sourceLat: Double, sourceLong: Double, destLat: Double, destLong: Double): Double {
        val earthRadiusKm = 6372.8
        val dLat = Math.toRadians(destLat - sourceLat)
        val dLon = Math.toRadians(destLong - sourceLong)
        val originLat = Math.toRadians(sourceLat)
        val destinationLat = Math.toRadians(destLat)

        val a =
            sin(dLat / 2).pow(2.toDouble()) + sin(dLon / 2).pow(2.toDouble()) * cos(originLat) * cos(destinationLat)
        val c = 2 * asin(sqrt(a))
        return earthRadiusKm * c
    }
}

data class BatchRecord(
    val csvRecord: CSVRecord,
    val assetScanRecord: AssetScanRecord
)

data class ExecutionResult(
    val executionStatus: AssetGeotagScanBulkImporterBase.ExecutionStatus,
    val executionSummary: StringBuilder,
    val csvRecord: CSVRecord
)

class AssetWrapper(
    val asset: Asset,
    val taskNbr: String,
    val srNbr: String,
    val appendSrRef: Boolean = false,
    val nullifySrRef: Boolean = false,
    val locationHistoryUpdate: Boolean = false
)