package com.r3.ncr.api.service.import

import com.r3.ncr.api.dto.ImportExecutionResponse
import com.r3.ncr.api.model.Customer
import com.r3.ncr.api.repository.CustomerRepository
import org.apache.commons.csv.CSVFormat
import org.apache.commons.csv.CSVParser
import org.springframework.stereotype.Component
import java.io.InputStream
import java.time.Duration
import java.time.LocalDateTime
import java.util.*


@Component
class CustomerBulkImporter(private val customerRepository: CustomerRepository) : BaseBulkImporter() {
    override fun processImportFile(modifiedBy: String, inputStream: InputStream): ImportExecutionResponse {
        val bufferedReader = inputStream.bufferedReader()
        val csvParser = CSVParser(bufferedReader, CSVFormat.DEFAULT, 0, 4)
        var newCount: Int = 0
        var updateCount: Int = 0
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
                val hqPostalCode = csvRecord.get(9)
                val hqCountry = csvRecord.get(10)

                val optionalCustomer = customerRepository.findByCustomerNbr(customerNbr)

                if (optionalCustomer.isPresent) {
                    val customer = optionalCustomer.get()
                    customerRepository.save(
                        customer.copy(
                            customerName = customerName,
                            contactPerson = contactPerson,
                            primaryEmail = primaryEmail,
                            primaryPhone = primaryPhone,
                            hqAddressline1 = hqAddressLine1,
                            hqAddressline2 = hqAddressLine2,
                            hqState = hqState,
                            hqCity = hqCity,
                            hqPostalcode = hqPostalCode,
                            hqCountry = hqCountry,
                            updatedBy = modifiedBy,
                            updatedAt = LocalDateTime.now()
                        )
                    )
                    updateCount++
                } else {
                    val uuid = UUID.randomUUID().toString()
                    val customer = Customer(
                        id = uuid,
                        customerNbr = customerNbr,
                        customerName = customerName,
                        contactPerson = contactPerson,
                        primaryEmail = primaryEmail,
                        primaryPhone = primaryPhone,
                        hqAddressline1 = hqAddressLine1,
                        hqAddressline2 = hqAddressLine2,
                        hqState = hqState,
                        hqCity = hqCity,
                        hqPostalcode = hqPostalCode,
                        hqCountry = hqCountry,
                        createdBy = modifiedBy,
                        updatedBy = modifiedBy,
                        createdAt = LocalDateTime.now(),
                        updatedAt = LocalDateTime.now()
                    )
                    customerRepository.save(customer)
                    newCount++
                }
            } catch (e: Exception) {
                failedCount++
            }
        }

        return ImportExecutionResponse(
            newCount,
            updateCount,
            failedCount,
            startTimeStamp,
            Duration.between(startTimeStamp, LocalDateTime.now()).toMillis(),
            ""
        )
    }

}