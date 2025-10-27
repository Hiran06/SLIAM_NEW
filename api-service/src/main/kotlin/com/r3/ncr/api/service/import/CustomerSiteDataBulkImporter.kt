package com.r3.ncr.api.service.import

import com.r3.ncr.api.dto.ImportExecutionResponse
import com.r3.ncr.api.enums.FileUploadStatus
import com.r3.ncr.api.exception.RecordValidationFailedException
import com.r3.ncr.api.extensions.formatMessage
import com.r3.ncr.api.extensions.validate
import com.r3.ncr.api.model.*
import com.r3.ncr.api.model.enum.AccountSiteStatus
import com.r3.ncr.api.model.enum.SiteStatus
import com.r3.ncr.api.repository.*
import com.r3.ncr.api.service.import.CustomerSiteDataBulkImporter.CustomerSiteDataHeader.*
import com.r3.ncr.api.service.import.ImportFieldValidation.*
import com.r3.ncr.api.service.import.data.*
import com.r3.ncr.api.utils.CsvUtils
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
    private val siteNameUpdatesRepository: SiteNameUpdatesRepository,
    private val customerSiteRawRepository: CustomerSiteRawRepository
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
        val customerMap = hashMapOf<String, Customer>()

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
                                    val customer = customerMap[customerRecord.customerNbr]
                                        ?: throw DataIntegrityViolationException("No such Customer exist ${customerRecord.customerNbr}")

                                    var updatedSite: Site? = null
                                    val site = siteRepository.findByNcrSiteId(siteRecord.siteNbr!!)
                                    if(site == null){
                                        siteRepository.save(siteRecord.toModel(modifiedBy, customer))
                                        executionStatus = ExecutionStatus.SUCCESS
                                        executionSummary = "New Record Added, Timestamp: ${LocalDateTime.now()}"
                                    }else{
                                        //val oldCustomer = site.customer
                                        val changes = getChanges(site, siteRecord, customerRecord)
                                        if(changes.first) {
                                            updatedSite = siteRepository.save(site.toUpdatedModel(modifiedBy, siteRecord, customer))
                                            executionStatus = ExecutionStatus.SUCCESS
                                            executionSummary = "Record Updated, ${changes.second} Timestamp: ${LocalDateTime.now()}"
                                        }else{
                                            executionStatus = ExecutionStatus.SKIPPED
                                            executionSummary = "Record Unchanged, Timestamp: ${LocalDateTime.now()}"
                                        }

                                        // update site_name_updates status to COMPLETED if siteName updated via CDM file
                                        completeSiteNameUpdatePendingRequest(updatedSite, siteRecord.siteName, modifiedBy)
                                    }
                                    saveRawData(customerRecord, siteRecord.siteNbr)
                                    successCount++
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
                                *csvRecord.map { CsvUtils.escapeAndSanitizeCsvField(it) }.toList().toTypedArray(),
                                CsvUtils.escapeAndSanitizeCsvField(executionStatus.value),
                                CsvUtils.escapeAndSanitizeCsvField(executionSummary)
                            )
                        }
                    }
                }
            }
        }
        customerMap.clear()

        return ImportExecutionResponse(
            FileUploadStatus.Completed,
            successCount,
            failedCount,
            startTimeStamp,
            Duration.between(startTimeStamp, LocalDateTime.now()).toMillis(),
            FileUploadStatus.Completed.name
        )
    }

    private fun saveRawData(customerRecord: CustomerRecord, siteNbr: String){
        val rawRecord = customerSiteRawRepository.findBySiteNbr(siteNbr)
        if(rawRecord == null){
            customerSiteRawRepository.save(customerRecord.toRawModel(siteNbr))
        }else{
            customerSiteRawRepository.save(rawRecord.toUpdateRawModel(customerRecord))
        }
    }

    private fun completeSiteNameUpdatePendingRequest(site: Site?, siteName: String?, modifiedBy: String){
        if (site?.id == null) return

        val existingSiteNameUpdates = siteNameUpdatesRepository.findBySiteIdAndStatus(
            site.id,
            SiteNameUpdates.SiteNameUpdateStatus.PendingSync
        )?: return

        // update site_name_updates status to DELETED if the site is inactive
        if(site.accountSiteStatusCode == AccountSiteStatus.I){
            existingSiteNameUpdates.status = SiteNameUpdates.SiteNameUpdateStatus.SiteDeleted
            existingSiteNameUpdates.updateCompletedBy = modifiedBy
            existingSiteNameUpdates.updateCompleteTimestamp = LocalDateTime.now()
            siteNameUpdatesRepository.save(existingSiteNameUpdates)
            return
        }

        if (existingSiteNameUpdates.newSiteName != siteName) return

        existingSiteNameUpdates.status = SiteNameUpdates.SiteNameUpdateStatus.Completed
        existingSiteNameUpdates.updateCompletedBy = modifiedBy
        existingSiteNameUpdates.updateCompleteTimestamp = LocalDateTime.now()
        siteNameUpdatesRepository.save(existingSiteNameUpdates)
    }

    private fun getChanges(
        site: Site, siteRecord: SiteRecord,
        customerRecord: CustomerRecord
    ): Pair<Boolean, String>{
        var isUpdate = false
        val changes = StringBuilder("Line has been updated. ")
        // Customer
        val oldCustomerRecord = customerSiteRawRepository.findBySiteNbr(siteRecord.siteNbr!!)!!
        if(customerRecord.customerNbr != oldCustomerRecord.customerNbr){
            isUpdate = true
            changes.append("[MCN]: ${oldCustomerRecord.customerNbr} -> ${customerRecord.customerNbr} ")
        }

        if(customerRecord.customerName != oldCustomerRecord.customerName){
            isUpdate = true
            changes.append("[Customer Name]: ${oldCustomerRecord.customerNbr} -> ${customerRecord.customerNbr} ")
        }

        if(customerRecord.operatingUnit != oldCustomerRecord.operatingUnit){
            isUpdate = true
            changes.append("[Operating Unit]: ${oldCustomerRecord.operatingUnit} -> ${customerRecord.operatingUnit} ")
        }

        if(customerRecord.accountName != oldCustomerRecord.accountName){
            isUpdate = true
            changes.append("[Account Name]: ${oldCustomerRecord.accountName} -> ${customerRecord.accountName} ")
        }

        // Site
        if(siteRecord.addressLine1 != site.addressLine1){
            isUpdate = true
            changes.append("[Address Line 1]: ${site.addressLine1} -> ${siteRecord.addressLine1} ")
        }

        if(siteRecord.addressLine2 != site.addressLine2){
            isUpdate = true
            changes.append("[Address Line 2]: ${site.addressLine2} -> ${siteRecord.addressLine2} ")
        }

        if(siteRecord.city != site.city){
            isUpdate = true
            changes.append("[City]: ${site.city} -> ${siteRecord.city} ")
        }

        if(siteRecord.postalCode != site.postalCode){
            isUpdate = true
            changes.append("[Postal Code]: ${site.postalCode} -> ${siteRecord.postalCode} ")
        }

        if(siteRecord.siteName != site.name){
            isUpdate = true
            changes.append("[Site Name]: ${site.name} -> ${siteRecord.siteName} ")
        }

        if(siteRecord.latitude != site.latitude){
            isUpdate = true
            changes.append("[Site Latitude]: ${site.latitude} -> ${siteRecord.latitude} ")
        }

        if(siteRecord.longitude != site.longitude){
            isUpdate = true
            changes.append("[Site Longitude]: ${site.longitude} -> ${siteRecord.longitude} ")
        }

        if(siteRecord.accountSiteStatusCode != site.accountSiteStatusCode.toString()){
            isUpdate = true
            changes.append("[Account Site Status Code]: ${site.accountSiteStatusCode} -> ${siteRecord.accountSiteStatusCode} ")
        }

        return Pair(isUpdate, changes.toString())
    }

    private fun processCustomerRecord(
        customerRecord: CustomerRecord,
        customerMap: MutableMap<String, Customer>,
        modifiedBy: String
    ){
        // Avoid DB Calls for duplicate customers
        if(customerMap.containsKey(customerRecord.customerNbr)
            && customerMap[customerRecord.customerNbr]!!.equals(customerRecord)) return

        if (validateRecord(customerRecord)) {
            val customer = customerRepository.findByCustomerNbr(customerRecord.customerNbr!!)

            if (customer != null) {
                val savedCustomer = customerRepository.save(
                    customer.toUpdatedModel(modifiedBy, customerRecord)
                )
                customerMap[customerRecord.customerNbr] = savedCustomer
            } else {
                val savedCustomer = customerRepository.save(customerRecord.toModel(modifiedBy))
                customerMap[customerRecord.customerNbr] = savedCustomer
            }
        }
    }

    private fun getCustomerRecordFromCSV(csvRecord: CSVRecord): CustomerRecord {
        return CustomerRecord(
            customerNbr = csvRecord.get(MCN),
            customerName = csvRecord.get(CustomerName),
            operatingUnit = csvRecord.get(OperatingUnit),
            accountName = csvRecord.get(AccountName),
            ncrIndustry = csvRecord.get(NCRIndustry)
        )
    }

    private fun getSiteRecordFromCSV(csvRecord: CSVRecord): SiteRecord {
        return SiteRecord(
            siteNbr = csvRecord.get(NCRSiteID),
            customerNbr = csvRecord.get(MCN),
            siteName = csvRecord.get(SiteName),
            branchNo = csvRecord.get(SiteBranchNumber),
            siteStatus = SiteStatus.Verified,
            accountSiteStatusCode = csvRecord.get(AccountSiteStatusCode),
            addressLine1 = csvRecord.get(AddressLine1),
            addressLine2 = csvRecord.get(AddressLine2),
            city = csvRecord.get(City),
            state = csvRecord.get(State),
            postalCode = csvRecord.get(PostalCode),
            country = csvRecord.get(Country),
            latitude = csvRecord.get(Latitude),
            longitude = csvRecord.get(Longitude)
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