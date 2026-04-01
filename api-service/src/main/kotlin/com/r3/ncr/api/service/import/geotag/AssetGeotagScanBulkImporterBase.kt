package com.r3.ncr.api.service.import.geotag

import com.r3.ncr.api.exception.RecordValidationFailedException
import com.r3.ncr.api.extensions.ValidationRule
import com.r3.ncr.api.extensions.formatMessage
import com.r3.ncr.api.extensions.validate
import com.r3.ncr.api.service.import.BaseBulkImporter
import com.r3.ncr.api.service.import.ImportFieldValidation.*
import com.r3.ncr.api.service.import.data.AssetScanRecord
import org.apache.commons.csv.CSVRecord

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