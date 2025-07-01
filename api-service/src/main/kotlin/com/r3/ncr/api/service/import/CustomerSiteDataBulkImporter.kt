package com.r3.ncr.api.service.import

import com.r3.ncr.api.dto.ImportExecutionResponse
import com.r3.ncr.api.enums.FileUploadStatus
import com.r3.ncr.api.exception.RecordValidationFailedException
import com.r3.ncr.api.extensions.formatMessage
import com.r3.ncr.api.extensions.validate
import com.r3.ncr.api.model.Customer
import com.r3.ncr.api.model.Site
import com.r3.ncr.api.model.SiteNameUpdates
import com.r3.ncr.api.model.enum.SiteStatus
import com.r3.ncr.api.repository.CustomerRepository
import com.r3.ncr.api.repository.FileUploadLogRepository
import com.r3.ncr.api.repository.SiteNameUpdatesRepository
import com.r3.ncr.api.repository.SiteRepository
import com.r3.ncr.api.service.import.CustomerSiteDataBulkImporter.CustomerSiteDataHeader.*
import com.r3.ncr.api.service.import.ImportFieldValidation.*
import com.r3.ncr.api.service.import.data.CustomerRecord
import com.r3.ncr.api.service.import.data.SiteRecord
import com.r3.ncr.api.service.import.data.toModel
import com.r3.ncr.api.service.import.data.toUpdatedModel
import org.apache.commons.csv.CSVFormat
import org.apache.commons.csv.CSVParser
import org.apache.commons.csv.CSVPrinter
import org.apache.commons.csv.CSVRecord
import org.slf4j.Logger
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Value
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.stereotype.Component
import java.io.File
import java.time.Duration
import java.time.LocalDateTime

@Component
open class CustomerSiteDataBulkImporter(
    private val fileUploadLogRepository: FileUploadLogRepository,
    private val siteRepository: SiteRepository,
    private val customerRepository: CustomerRepository,
    private val siteNameUpdatesRepository: SiteNameUpdatesRepository
) : BaseBulkImporter() {
    private val logger: Logger = LoggerFactory.getLogger(this::class.java)

    private enum class CustomerSiteDataHeader {
        CustomerID, CustomerName, MCN, OperatingUnit, AccountName, NCRIndustry, NCRSiteID, SiteName, SiteBranchNumber, AddressLine1, AddressLine2, City, State, PostalCode, Country, Latitude, Longitude, AccountSiteStatusCode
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

        var successCount = 0
        var failedCount = 0
        val startTimeStamp = LocalDateTime.now()
        val customerMap = hashMapOf<CustomerRecord, Customer>()

        validateImportFileLocation(uploadDir, importFile)

        importFile.bufferedReader().use { inBufferedReader ->
            summaryFile.bufferedWriter().use { outBufferedWriter ->
                prepareSummaryHeader(inBufferedReader, outBufferedWriter, 1) //To Skip Source Headers & write

                CSVParser(
                    inBufferedReader,
                    CSVFormat.Builder.create().setHeader(CustomerSiteDataHeader::class.java).build()
                ).use { csvParser ->
                    CSVPrinter(outBufferedWriter, CSVFormat.Builder.create().build()).use { csvPrinter ->
                        for (csvRecord in csvParser) {
                            if(isResetRequested) return null

                            var executionStatus = ExecutionStatus.FAILED
                            var executionSummary = "N/A"
                            try {
                                val customerRecord = getCustomerRecordFromCSV(csvRecord)
                                val siteRecord = getSiteRecordFromCSV(csvRecord)
                                if (validateRecord(siteRecord)) {
                                    processCustomerRecord(customerRecord, customerMap, modifiedBy)
                                    val customer = customerMap[customerRecord]
                                        ?: throw DataIntegrityViolationException("No such Customer exist ${customerRecord.customerNbr}")

                                    val site = siteRepository.findByNcrSiteId(siteRecord.siteNbr!!)
                                    if(site == null){
                                        siteRepository.save(siteRecord.toModel(modifiedBy, customer))
                                        executionStatus = ExecutionStatus.SUCCESS
                                    }else{
                                        val isUpdate = getChanges(site, siteRecord)
                                        if(isUpdate.first) {
                                            siteRepository.save(site.toUpdatedModel(modifiedBy, siteRecord))
                                            executionStatus = ExecutionStatus.SUCCESS
                                        }else{
                                            executionStatus = ExecutionStatus.SKIPPED
                                        }
                                    }
                                    successCount++

                                    // update site_name_updates status to COMPLETED if siteName updated via CDM file
                                    if(site != null && site.id != null) {
                                        val existingSiteNameUpdates = siteNameUpdatesRepository.findBySiteIdAndStatus(
                                            site.id,
                                            SiteNameUpdates.SiteNameUpdateStatus.PendingSync
                                        )
                                        if(existingSiteNameUpdates != null) {
                                            existingSiteNameUpdates.status = SiteNameUpdates.SiteNameUpdateStatus.Completed
                                            existingSiteNameUpdates.updateCompletedBy = modifiedBy
                                            existingSiteNameUpdates.updateCompleteTimestamp = LocalDateTime.now()
                                            siteNameUpdatesRepository.save(existingSiteNameUpdates)
                                        }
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
                            } catch (e: Exception) {
                                failedCount++
                                executionSummary =
                                    "Cause: " + e.message + " # " + (e.cause?.let { it.toString() + (it.cause ?: "") }
                                        ?: "")
                                logger.info("Record failed: Cause: " + e.formatMessage())
                            }
                            csvPrinter.printRecord(
                                *csvRecord.toList().toTypedArray(),
                                executionStatus.value,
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

    private fun getChanges(site: Site, siteRecord: SiteRecord): Pair<Boolean, String>{
        var isUpdate = false
        if(site.customer?.customerNbr != siteRecord.customerNbr || site.accountSiteStatusCode?.name != siteRecord.accountSiteStatusCode ||
            site.addressLine1 != siteRecord.addressLine1 || site.addressLine2 != siteRecord.addressLine2 ||
            site.city != siteRecord.city || site.postalCode != siteRecord.postalCode ||
            site.name != siteRecord.siteName || site.latitude != siteRecord.latitude || site.longitude != siteRecord.longitude){
            isUpdate = true
        }
        val changes = StringBuilder("Line has been updated. ")

        return Pair(isUpdate, changes.toString())
    }

    private fun processCustomerRecord(
        customerRecord: CustomerRecord,
        customerMap: MutableMap<CustomerRecord, Customer>,
        modifiedBy: String
    ){
        // Avoid DB Calls for duplicate customers
        if(!customerMap.containsKey(customerRecord)){
            if (validateRecord(customerRecord)) {
                val customer = customerRepository.findByCustomerNbr(customerRecord.customerNbr!!)

                if (customer != null) {
                    val savedCustomer = customerRepository.save(
                        customer.toUpdatedModel(modifiedBy, customerRecord)
                    )
                    customerMap[customerRecord] = savedCustomer
                } else {
                    val savedCustomer = customerRepository.save(customerRecord.toModel(modifiedBy))
                    customerMap[customerRecord] = savedCustomer
                }
            }
        }
    }

    private fun getCustomerRecordFromCSV(csvRecord: CSVRecord): CustomerRecord {
        val customerName = csvRecord.get(CustomerName)
        val customerNbr = csvRecord.get(MCN)
        val operatingUnit = csvRecord.get(OperatingUnit)
        val accountName = csvRecord.get(AccountName)
        val ncrIndustry = csvRecord.get(NCRIndustry)

        return CustomerRecord(
            customerNbr = customerNbr,
            customerName = customerName,
            operatingUnit = operatingUnit,
            accountName = accountName,
            ncrIndustry = ncrIndustry
        )
    }

    private fun getSiteRecordFromCSV(csvRecord: CSVRecord): SiteRecord {
        val customerNbr = csvRecord.get(MCN)
        val siteNbr = csvRecord.get(NCRSiteID)
        val siteName = csvRecord.get(SiteName)
        val branchNo = csvRecord.get(SiteBranchNumber)
        val addressLine1 = csvRecord.get(AddressLine1)
        val addressLine2 = csvRecord.get(AddressLine2)
        val city = csvRecord.get(City)
        val state = csvRecord.get(State)
        val postalCode = csvRecord.get(PostalCode)
        val country = csvRecord.get(Country)
        val latitude = csvRecord.get(Latitude)
        val longitude = csvRecord.get(Longitude)
        val accountSiteStatusCode = csvRecord.get(AccountSiteStatusCode)
        val siteStatus = SiteStatus.Verified

        return SiteRecord(
            siteNbr = siteNbr,
            customerNbr = customerNbr,
            siteName = siteName,
            branchNo = branchNo,
            siteStatus = siteStatus,
            accountSiteStatusCode = accountSiteStatusCode,
            addressLine1 = addressLine1,
            addressLine2 = addressLine2,
            city = city,
            state = state,
            postalCode = postalCode,
            country = country,
            latitude = latitude,
            longitude = longitude
        )
    }

    private fun validateRecord(customerRecord: CustomerRecord): Boolean {
        val errorMessage = StringBuilder()
        try {
            errorMessage.append(
                listOf(
                    customerRecord.customerNbr.validate(
                        fieldName = "Customer Nbr",
                        mandatory = true,
                        maxLen = CustomerNbrValidation.maxLength,
                        minLen = CustomerNbrValidation.minLength,
                        rules = CustomerNbrValidation.rules
                    ), customerRecord.customerName.validate(
                        fieldName = "Customer Name",
                        mandatory = true,
                        maxLen = 60
                    ), customerRecord.operatingUnit.validate(
                        fieldName = "Operating Unit",
                        maxLen = 20
                    ), customerRecord.accountName.validate(
                        fieldName = "Account Name",
                        maxLen = 80
                    ), customerRecord.ncrIndustry.validate(
                        fieldName = "Ncr Industry",
                        maxLen = 20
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

    private fun validateRecord(siteRecord: SiteRecord): Boolean {
        val errorMessage = StringBuilder()
        try {
            errorMessage.append(
                listOf(
                    siteRecord.customerNbr.validate(
                        fieldName = "Customer Nbr",
                        mandatory = true,
                        maxLen = CustomerNbrValidation.maxLength,
                        minLen = CustomerNbrValidation.minLength,
                        rules = CustomerNbrValidation.rules
                    ), siteRecord.siteNbr.validate(
                        fieldName = "NCR Site Id",
                        mandatory = true,
                        maxLen = SiteNbrValidation.maxLength,
                        minLen = SiteNbrValidation.minLength,
                        rules = SiteNbrValidation.rules
                    ), siteRecord.siteName.validate(
                        fieldName = "Site Name",
                        maxLen = 360
                    ), siteRecord.branchNo.validate(
                        fieldName = "Branch No",
                        maxLen = 150
                    ), siteRecord.addressLine1.validate(
                        fieldName = "Address Line 1",
                        maxLen = 240
                    ), siteRecord.addressLine2.validate(
                        fieldName = "Address Line 2",
                        maxLen = 240
                    ), siteRecord.city.validate(
                        fieldName = "City",
                        maxLen = 40
                    ), siteRecord.state.validate(
                        fieldName = "State",
                        maxLen = 75
                    ), siteRecord.postalCode.validate(
                        fieldName = "PostalCode",
                        maxLen = 20
                    ), siteRecord.country.validate(
                        fieldName = "country",
                        maxLen = 64
                    ), siteRecord.latitude.validate(
                        fieldName = "Site Latitude",
                        maxLen = LatitudeValidation.maxLength,
                        rules = LatitudeValidation.rules
                    ), siteRecord.longitude.validate(
                        fieldName = "Site Longitude",
                        maxLen = LongitudeValidation.maxLength,
                        rules = LongitudeValidation.rules
                    ), siteRecord.accountSiteStatusCode.validate(
                        fieldName = "Account Site Status Code",
                        mandatory = true,
                        rules = AccountSiteStatusCodeValidation.rules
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

    private enum class ExecutionStatus(val value: String) {
        SUCCESS("Success"),
        FAILED("Fail"),
        SKIPPED("Skipped")
    }


}