package com.r3.ncr.api.service.import

import com.r3.ncr.api.dto.ImportExecutionResponse
import com.r3.ncr.api.exception.RecordValidationFailedException
import com.r3.ncr.api.model.Asset
import com.r3.ncr.api.model.Service
import com.r3.ncr.api.model.enum.ContractCategory
import com.r3.ncr.api.model.enum.ServiceCategory
import com.r3.ncr.api.repository.AssetRepository
import com.r3.ncr.api.repository.ContractRepository
import com.r3.ncr.api.repository.CustomerRepository
import com.r3.ncr.api.service.import.data.ContractRecord
import com.r3.ncr.api.service.import.data.toModel
import com.r3.ncr.api.service.import.data.toUpdateModel
import com.r3.ncr.api.utils.ImpexUtil
import com.r3.ncr.cordapp.states.contract.ContractStatus
import org.apache.commons.csv.CSVFormat
import org.apache.commons.csv.CSVParser
import org.slf4j.Logger
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Component
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.time.Duration
import java.time.LocalDateTime
import java.util.*

@Component
class ContractBulkImporter(private val contractRepository: ContractRepository, private val customerRepository: CustomerRepository, private val assetRepository: AssetRepository) : BaseBulkImporter() {
    private val logger: Logger = LoggerFactory.getLogger(ContractBulkImporter::class.java)
    override fun processImportFile(modifiedBy: String, importFile: File, summaryFile: File): ImportExecutionResponse {
        val inputStream = FileInputStream(importFile)
        val inBufferedReader = inputStream.bufferedReader()

        val outputStream = FileOutputStream(summaryFile)
        val outBufferedWriter = outputStream.bufferedWriter()

        prepareSummaryHeader(inBufferedReader, outBufferedWriter, 5) //To Skip Source Headers & write

        val csvParser = CSVParser(inBufferedReader, CSVFormat.DEFAULT)
        var successCount: Int = 0
        var failedCount: Int = 0
        val startTimeStamp = LocalDateTime.now()
        for (csvRecord in csvParser) {
            var executionStatus = false
            var executionSummary = "N/A"
            try {
                val contractNbr = csvRecord.get(0)
                val category = ContractCategory.valueOf(csvRecord.get(1))
                val customerNo = csvRecord.get(2)
                val ncrId = csvRecord.get(3)
                val status = ContractStatus.valueOf(csvRecord.get(4))
                val startDate = ImpexUtil.toLocalDateTime(csvRecord.get(5))
                val endDate = ImpexUtil.toLocalDateTime(csvRecord.get(6))
                val assets = ImpexUtil.splitToList(csvRecord.get(7))
                val services = ImpexUtil.splitToList(csvRecord.get(8))

                val serviceList: List<ServiceCategory> = services.map { ServiceCategory.valueOf(it) }

                val contractRecord = ContractRecord(contractNbr, category, customerNo, ncrId, status, startDate.toLocalDate(), endDate.toLocalDate(), assets, serviceList)

                if(validateRecord(contractRecord)){
                    val customer = customerRepository.findByCustomerNbr(customerNo).orElseThrow {
                        error("Customer doesn't exist. customerNo: $customerNo")
                    }
                    val assetList = assetRepository.findBySerialNbrIn(assets)
                    val optionalContract = contractRepository.findByContractNbr(contractNbr)
                    if (optionalContract.isPresent) {
                        val serviceSet = serviceList.map{ Service(null, it, optionalContract.get().id, null) }.toMutableSet()
                        contractRepository.save(optionalContract.get().toUpdateModel(modifiedBy, ContractStatus.Initialized, contractRecord, customer, assetList.toMutableSet(), serviceSet))
                    } else {
                        val contractId = UUID.randomUUID().toString()
                        val serviceSet = serviceList.map{ Service(null, it, contractId, null) }.toMutableSet()
                        contractRepository.save(contractRecord.toModel(contractId, modifiedBy, ContractStatus.Initialized, customer, assetList.toMutableSet(), serviceSet))
                    }
                    executionStatus = true
                    successCount++
                }
            } catch (e: Exception) {
                failedCount++
                executionSummary="Cause: " + e.message+" # "+ e.cause + e.cause?.cause
                logger.info("Record failed: Cause: " + e.cause + " "+e.cause?.cause)
            }
            outBufferedWriter.write(csvRecord.toList().joinToString(separator = ",")+","+(if(executionStatus) "Success" else "Fail")+","+executionSummary+System.lineSeparator())
        }

        try {
            outBufferedWriter.flush()
            outBufferedWriter.close()
            outputStream.close()
            inBufferedReader.close()
            inputStream.close()
        } catch (e: Exception) {
            logger.info("Failed during file resource release" + e.cause + " "+e.cause?.cause)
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