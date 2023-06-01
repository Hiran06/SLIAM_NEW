package com.r3.ncr.api.service.import

import com.r3.ncr.api.config.UserGroup
import com.r3.ncr.api.dto.ImportExecutionResponse
import com.r3.ncr.api.enums.FileUploadStatus
import com.r3.ncr.api.exception.RecordValidationFailedException
import com.r3.ncr.api.extensions.formatMessage
import com.r3.ncr.api.model.enum.SiteStatus
import com.r3.ncr.api.repository.CustomerRepository
import com.r3.ncr.api.repository.SiteRepository
import com.r3.ncr.api.service.KeycloakManagementService
import com.r3.ncr.api.service.SiteService
import com.r3.ncr.api.service.import.CustomerSiteDataBulkImporter.CustomerSiteDataHeader.*
import com.r3.ncr.api.service.import.data.CustomerRecord
import com.r3.ncr.api.service.import.data.SiteRecord
import com.r3.ncr.api.service.import.data.toModel
import com.r3.ncr.api.service.import.data.toUpdatedModel
import org.apache.commons.csv.CSVFormat
import org.apache.commons.csv.CSVParser
import org.apache.commons.csv.CSVPrinter
import org.slf4j.Logger
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Component
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.time.Duration
import java.time.LocalDateTime

@Component
class CustomerSiteDataBulkImporter(
    private val siteService: SiteService,
    private val siteRepository: SiteRepository,
    private val customerRepository: CustomerRepository,
    private val userService: KeycloakManagementService
) : BaseBulkImporter() {
    private val logger: Logger = LoggerFactory.getLogger(this::class.java)

    private enum class CustomerSiteDataHeader {
        CustomerID, CustomerName, MCN, OperatingUnit, AccountName, NCRIndustry, NCRSiteID, SiteName, SiteBranchNumber, AddressLine1, AddressLine2, City, State, PostalCode, Country, Latitude, Longitude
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
                    CSVFormat.Builder.create().setHeader(CustomerSiteDataHeader::class.java).build()
                ).use { csvParser ->
                    CSVPrinter(outBufferedWriter, CSVFormat.Builder.create().build()).use { csvPrinter ->
                        for (csvRecord in csvParser) {
                            var executionStatus = false
                            var executionSummary = "N/A"
                            try {
                                val customerName = csvRecord.get(CustomerName)
                                val customerNbr = csvRecord.get(MCN)
                                val operatingUnit = csvRecord.get(OperatingUnit)
                                val accountName = csvRecord.get(AccountName)
                                val ncrIndustry = csvRecord.get(NCRIndustry)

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
                                val siteStatus = SiteStatus.UnVerified

                                val customerRecord = CustomerRecord(
                                    customerNbr = customerNbr,
                                    customerName = customerName,
                                    operatingUnit = operatingUnit,
                                    accountName = accountName,
                                    ncrIndustry = ncrIndustry
                                )

                                val siteRecord = SiteRecord(
                                    siteNbr = siteNbr,
                                    customerNbr = customerNbr,
                                    siteName = siteName,
                                    branchNo = branchNo,
                                    siteStatus = siteStatus,
                                    addressLine1 = addressLine1,
                                    addressLine2 = addressLine2,
                                    city = city,
                                    state = state,
                                    postalCode = postalCode,
                                    country = country,
                                    latitude = latitude,
                                    longitude = longitude
                                )

                                if (validateRecord(customerRecord)) {
                                    val optionalCustomer = customerRepository.findByCustomerNbr(customerNbr)

                                    if (optionalCustomer.isPresent) {
                                        customerRepository.save(
                                            optionalCustomer.get().toUpdatedModel(modifiedBy, customerRecord)
                                        )
                                    } else {
                                        val savedCustomer = customerRepository.save(customerRecord.toModel(modifiedBy))
                                        savedCustomer.id.let {
                                            userService.createSubGroup(
                                                savedCustomer.id!!,
                                                savedCustomer.customerNbr,
                                                savedCustomer.customerName,
                                                UserGroup.NCR_CLIENT_GROUP.groupName
                                            )
                                        }
                                    }
                                }

                                if (validateRecord(siteRecord)) {
                                    val site = siteRepository.findByNcrSiteId(siteNbr)
                                    val customer = customerRepository.findByCustomerNbr(customerNbr).orElseThrow {
                                        error("No Such Customer Exist: $customerNbr")
                                    }

                                    val updatedSite = if (site != null) {
                                        siteRepository.save(site.toUpdatedModel(modifiedBy, siteRecord))
                                    } else {
                                        siteRepository.save(siteRecord.toModel(modifiedBy, customer))
                                    }
                                    executionStatus = true
                                    successCount++
                                }
                            } catch (e: Exception) {
                                failedCount++
                                executionSummary = "Cause: " + e.message + " # " + e.cause + e.cause?.cause
                                logger.info("Record failed: Cause: " + e.cause + " " + e.cause?.cause, e)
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

    private fun validateRecord(customerRecord: CustomerRecord): Boolean {
        val errorMessage = StringBuilder()
        try {
            if (customerRecord.customerNbr.isNullOrBlank()) {
                errorMessage.append(" # Customer Nbr field can't be left blank")
            }

            if (customerRecord.customerName.isNullOrBlank()) {
                errorMessage.append(" # Customer Name field can't be left blank")
            }
        } catch (e: Exception) {
            throw RecordValidationFailedException(" # Record validation failed")
        }

        if (errorMessage.isNotBlank()) {
            throw RecordValidationFailedException(errorMessage.toString())
        }
        return true
    }

    private fun validateRecord(siteRecord: SiteRecord): Boolean {
        val errorMessage = StringBuilder()
        try {
            if (siteRecord.siteNbr.isNullOrBlank()) {
                errorMessage.append(" # NCR SiteId field can't be left blank")
            }

            if (siteRecord.latitude.isNullOrBlank()) {
                errorMessage.append(" # Site Latitude field can't be left blank")
            }

            if (siteRecord.longitude.isNullOrBlank()) {
                errorMessage.append(" # Site Longitude field can't be left blank")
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