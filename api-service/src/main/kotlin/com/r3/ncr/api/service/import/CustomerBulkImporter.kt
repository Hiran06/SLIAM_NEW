package com.r3.ncr.api.service.import

import com.r3.ncr.api.config.UserGroup
import com.r3.ncr.api.dto.ImportExecutionResponse
import com.r3.ncr.api.enums.FileUploadStatus
import com.r3.ncr.api.exception.RecordValidationFailedException
import com.r3.ncr.api.extensions.formatMessage
import com.r3.ncr.api.repository.CustomerRepository
import com.r3.ncr.api.service.KeycloakManagementService
import com.r3.ncr.api.service.import.data.CustomerRecord
import com.r3.ncr.api.service.import.data.toModel
import com.r3.ncr.api.service.import.data.toUpdatedModel
import com.r3.ncr.cordapp.flows.toBooleanVal
import org.apache.commons.csv.CSVFormat
import org.apache.commons.csv.CSVParser
import org.apache.commons.csv.CSVPrinter
import org.slf4j.Logger
import org.slf4j.LoggerFactory
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.stereotype.Component
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.time.Duration
import java.time.LocalDateTime


@Component
class CustomerBulkImporter(
    private val customerRepository: CustomerRepository,
    private val userService: KeycloakManagementService
) : BaseBulkImporter() {
    private val logger: Logger = LoggerFactory.getLogger(this::class.java)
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
                prepareSummaryHeader(inBufferedReader, outBufferedWriter, 5) //To Skip Source Headers & write

                CSVParser(
                    inBufferedReader,
                    CSVFormat.Builder.create().build()
                ).use { csvParser ->
                    CSVPrinter(outBufferedWriter, CSVFormat.Builder.create().build()).use { csvPrinter ->

                        for (csvRecord in csvParser) {
                            var executionStatus = false
                            var executionSummary = "N/A"
                            try {
                                val customerNbr = csvRecord.get(0)
                                val customerName = csvRecord.get(1)
                                val contactPerson = csvRecord.get(2)
                                val primaryEmail = csvRecord.get(3)
                                val primaryPhone = csvRecord.get(4)
                                val hqAddressLine1 = csvRecord.get(5)
                                val hqAddressLine2 = csvRecord.get(6)
                                val hqState = csvRecord.get(7)
                                val hqCity = csvRecord.get(8)
                                val hqProvince = csvRecord.get(9)
                                val hqPostalCode = csvRecord.get(10)
                                val hqCounty = csvRecord.get(11)
                                val hqCountry = csvRecord.get(12)
                                val isActive = csvRecord.get(13).toBooleanVal()

                                val customerRecord = CustomerRecord(
                                    customerNbr = customerNbr,
                                    customerName = customerName,
                                    contactPerson = contactPerson,
                                    primaryEmail = primaryEmail,
                                    primaryPhone = primaryPhone,
                                    hqAddressLine1 = hqAddressLine1,
                                    hqAddressLine2 = hqAddressLine2,
                                    hqState = hqState,
                                    hqCity = hqCity,
                                    hqProvince = hqProvince,
                                    hqPostalCode = hqPostalCode,
                                    hqCounty = hqCounty,
                                    hqCountry = hqCountry,
                                    active = isActive
                                )

                                if (validateRecord(customerRecord)) {
                                    val customer = customerRepository.findByCustomerNbr(customerRecord.customerNbr!!)

                                    if (customer != null) {
                                        customerRepository.save(
                                            customer.toUpdatedModel(modifiedBy, customerRecord)
                                        )
                                    } else {
                                        val savedCustomer = customerRepository.save(customerRecord.toModel(modifiedBy))
                                        savedCustomer.id.let {
                                            userService.createSubGroup(
                                                savedCustomer.id!!,
                                                savedCustomer.customerNbr!!,
                                                savedCustomer.customerName,
                                                UserGroup.NCR_CLIENT_GROUP.groupName
                                            )
                                        }
                                    }
                                    executionStatus = true
                                    successCount++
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

    private fun validateRecord(customerRecord: CustomerRecord): Boolean {
        val errorMessage = StringBuilder()
        try {
            if (customerRecord.customerNbr.isNullOrBlank()) {
                errorMessage.append(" # Customer Nbr field can't be left blank")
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