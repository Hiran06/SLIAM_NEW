package com.r3.ncr.api.service.import

import com.r3.ncr.api.dto.ImportExecutionResponse
import com.r3.ncr.api.exception.CustomerNotFoundException
import com.r3.ncr.api.exception.RecordValidationFailedException
import com.r3.ncr.api.model.Contract
import com.r3.ncr.api.model.ContractAsset
import com.r3.ncr.api.model.enum.ContractCategory
import com.r3.ncr.api.model.enum.ContractStatus
import com.r3.ncr.api.repository.AssetRepository
import com.r3.ncr.api.repository.ContractRepository
import com.r3.ncr.api.repository.CustomerRepository
import com.r3.ncr.api.service.import.data.AssetRecord
import com.r3.ncr.api.service.import.data.ContractRecord
import com.r3.ncr.api.service.import.data.toModel
import com.r3.ncr.api.service.import.data.toUpdateModel
import com.r3.ncr.api.utils.ImpexUtil
import org.apache.commons.csv.CSVFormat
import org.apache.commons.csv.CSVParser
import org.slf4j.Logger
import org.slf4j.LoggerFactory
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
class ContractBulkImporter(private val contractRepository: ContractRepository, private val customerRepository: CustomerRepository, private val assetRepository: AssetRepository) : BaseBulkImporter() {
    private val logger: Logger = LoggerFactory.getLogger(ContractBulkImporter::class.java)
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
                val category = ContractCategory.valueOf(csvRecord.get(1))
                val customerNo = csvRecord.get(2)
                val ncrId = csvRecord.get(3)
                val status = ContractStatus.valueOf(csvRecord.get(4))
                val startDate = ImpexUtil.toLocalDateTime(csvRecord.get(5))
                val endDate = ImpexUtil.toLocalDateTime(csvRecord.get(6))
                val assets = ImpexUtil.splitToArray(csvRecord.get(7))
                val services = ImpexUtil.splitToArray(csvRecord.get(8))

                val contractRecord = ContractRecord(contractNbr, category, customerNo, ncrId, status, startDate.toLocalDate(), endDate.toLocalDate(), assets, services)

                if(validateRecord(contractRecord)){
                    val customer = customerRepository.findByCustomerNbr(customerNo).orElseThrow {
                        error("Customer doesn't exist. customerNo: $customerNo")
                    }
                    val assetList = assetRepository.findBySerialNbrIn(assets.toList())

                    val optionalContract = contractRepository.findByContractNbr(contractNbr)
                    if (optionalContract.isPresent) {
                        val contractAssets = assetList.map{ ContractAsset(optionalContract.get(), it, modifiedBy)  }
                        contractRepository.save(optionalContract.get().toUpdateModel(modifiedBy, contractRecord, customer, contractAssets.toSet()))
                    } else {
                        val contract = contractRepository.save(contractRecord.toModel(UUID.randomUUID().toString(), modifiedBy, customer, null))
                        val contractAssets = assetList.map{ ContractAsset(contract, it, modifiedBy)  }
                        contractRepository.save(contractRecord.toModel(UUID.randomUUID().toString(), modifiedBy, customer, contractAssets.toSet()))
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

    private fun validateRecord(contractRecord: ContractRecord): Boolean {
        val errorMessage = StringBuilder()
        try {
            if(contractRecord.contractNbr.isNullOrBlank()){
                errorMessage.append("Contract Nbr field can't be left blank")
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