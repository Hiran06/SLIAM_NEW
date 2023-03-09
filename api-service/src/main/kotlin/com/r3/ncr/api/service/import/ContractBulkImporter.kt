package com.r3.ncr.api.service.import

import com.r3.ncr.api.dto.ImportExecutionResponse
import com.r3.ncr.api.exception.CustomerNotFoundException
import com.r3.ncr.api.model.Contract
import com.r3.ncr.api.model.enum.ContractCategory
import com.r3.ncr.api.model.enum.ContractStatus
import com.r3.ncr.api.repository.ContractRepository
import com.r3.ncr.api.repository.CustomerRepository
import com.r3.ncr.api.utils.ImpexUtil
import org.apache.commons.csv.CSVFormat
import org.apache.commons.csv.CSVParser
import org.springframework.format.datetime.joda.DateTimeFormatterFactory
import org.springframework.format.datetime.joda.DateTimeParser
import org.springframework.stereotype.Component
import java.io.File
import java.io.FileInputStream
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.util.*

@Component
class ContractBulkImporter(private val contractRepository: ContractRepository, private val customerRepository: CustomerRepository) : BaseBulkImporter() {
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
                val contractNbr = csvRecord.get(0)
                val category = csvRecord.get(1)
                val customerNo = csvRecord.get(2)
                val ncrId = csvRecord.get(3)
                val status = csvRecord.get(4)
                val startDate = ImpexUtil.toLocalDateTime(csvRecord.get(5))
                val endDate = ImpexUtil.toLocalDateTime(csvRecord.get(6))

                val optionalContract = contractRepository.findByContractNbr(contractNbr)

                val optCustomer = customerRepository.findByCustomerNbr(customerNo)
                if(!optCustomer.isPresent){
                    throw CustomerNotFoundException("Customer doesn't exist. customerNo: $customerNo")
                }

                val customer = optCustomer.get()

                if (optionalContract.isPresent) {
                    val contract = optionalContract.get()
                    contractRepository.save(
                        contract.copy(
                            category = ContractCategory.valueOf(category),
                            customer = customer,
                            ncrId = ncrId,
                            status = ContractStatus.valueOf(status),
                            startDate = startDate.toLocalDate(),
                            endDate = endDate.toLocalDate(),
                            updatedBy = modifiedBy,
                            updatedAt = LocalDateTime.now()
                        )
                    )
                    successCount++
                } else {
                    val uuid = UUID.randomUUID().toString()
                    val contract = Contract(
                        id = uuid,
                        contractNbr = contractNbr,
                        category = ContractCategory.valueOf(category),
                        ncrId = ncrId,
                        status = ContractStatus.valueOf(status),
                        startDate = startDate.toLocalDate(),
                        endDate = endDate.toLocalDate(),
                        createdBy = modifiedBy,
                        updatedBy = modifiedBy,
                        createdAt = LocalDateTime.now(),
                        updatedAt = LocalDateTime.now(),
                        customer = customer
                    )
                    contractRepository.save(contract)
                    successCount++
                }
            } catch (e: Exception) {
                failedCount++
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

}