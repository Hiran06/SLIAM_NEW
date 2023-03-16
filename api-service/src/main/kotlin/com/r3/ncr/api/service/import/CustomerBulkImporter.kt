package com.r3.ncr.api.service.import

import com.r3.ncr.api.dto.ImportExecutionResponse
import com.r3.ncr.api.exception.RecordValidationFailedException
import com.r3.ncr.api.repository.CustomerRepository
import com.r3.ncr.api.service.import.data.CustomerRecord
import com.r3.ncr.api.service.import.data.toModel
import com.r3.ncr.api.service.import.data.toUpdatedModel
import com.r3.ncr.api.utils.ImpexUtil
import org.apache.commons.csv.CSVFormat
import org.apache.commons.csv.CSVParser
import org.slf4j.Logger
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Component
import java.io.File
import java.io.FileInputStream
import java.time.Duration
import java.time.LocalDateTime
import java.util.*


@Component
class CustomerBulkImporter(private val customerRepository: CustomerRepository) : BaseBulkImporter() {
    private val logger: Logger = LoggerFactory.getLogger(CustomerBulkImporter::class.java)
    override fun processImportFile(modifiedBy: String, importFile: File): ImportExecutionResponse {
        val inputStream = FileInputStream(importFile)
        val bufferedReader = inputStream.bufferedReader()
        skipLines(bufferedReader, 5) //To Skip Headers

        val csvParser = CSVParser(bufferedReader, CSVFormat.DEFAULT)
        var successCount: Int = 0
        var failedCount: Int = 0
        val startTimeStamp = LocalDateTime.now()
        for (csvRecord in csvParser) {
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
                val isActive = ImpexUtil.toBooleanVal(csvRecord.get(13))

                val customerRecord = CustomerRecord(customerNbr, customerName, contactPerson, primaryEmail, primaryPhone, hqAddressLine1, hqAddressLine2, hqState, hqCity, hqProvince, hqPostalCode, hqCounty, hqCountry, isActive)
                if( validateRecord(customerRecord) ){
                    val optionalCustomer = customerRepository.findByCustomerNbr(customerNbr)

                    if (optionalCustomer.isPresent) {
                        customerRepository.save(optionalCustomer.get().toUpdatedModel(modifiedBy, customerRecord))
                    } else {
                        customerRepository.save(customerRecord.toModel(UUID.randomUUID().toString(), modifiedBy))
                    }
                    successCount++
                }
            } catch (e: Exception) {
                failedCount++
                logger.info("Record failed: Cause: " + e.cause + " "+e.cause?.cause)
            }
        }

        return ImportExecutionResponse(
            successCount,
            failedCount,
            startTimeStamp,
            Duration.between(startTimeStamp, LocalDateTime.now()).toMillis(),
            ""
        )
    }

    private fun validateRecord(customerRecord: CustomerRecord): Boolean {
        val errorMessage = StringBuilder()
        try {
            if(customerRecord.customerNbr.isNullOrBlank()){
                errorMessage.append("Customer Nbr field can't be left blank")
            }
        } catch(e: Exception){
            throw RecordValidationFailedException("Record validation failed")
        }

        if(errorMessage.isNotBlank()){
            throw RecordValidationFailedException(errorMessage.toString())
        }
        return true
    }

}