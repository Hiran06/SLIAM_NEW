package com.r3.ncr.api.service.import

import com.r3.ncr.api.dto.ImportExecutionResponse
import com.r3.ncr.api.exception.RecordValidationFailedException
import com.r3.ncr.api.model.enum.ServiceCategory
import com.r3.ncr.api.repository.AssetRepository
import com.r3.ncr.api.repository.ContractRepository
import com.r3.ncr.api.repository.ServiceRepository
import com.r3.ncr.api.service.import.data.ServiceRecord
import com.r3.ncr.api.service.import.data.toModel
import com.r3.ncr.api.service.import.data.toUpdateModel
import org.apache.commons.csv.CSVFormat
import org.apache.commons.csv.CSVParser
import org.slf4j.Logger
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Component
import java.io.File
import java.io.FileInputStream
import java.time.Duration
import java.time.LocalDateTime

@Component
class ServiceBulkImporter(private val serviceRepository: ServiceRepository, private val contractRepository: ContractRepository,private val assetRepository: AssetRepository) : BaseBulkImporter() {
    private val logger: Logger = LoggerFactory.getLogger(ServiceBulkImporter::class.java)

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
                val serviceNbr = csvRecord.get(0)
                val serviceCategory = ServiceCategory.valueOf(csvRecord.get(1))
                val serviceDesc = serviceCategory.description
                val contractNbr = csvRecord.get(3)
                val assetSerialNo = csvRecord.get(4)

                val serviceRecord = ServiceRecord(serviceNbr, serviceCategory, serviceDesc, contractNbr, assetSerialNo)

                if(validateRecord(serviceRecord)){
                    val optionalService = serviceRepository.findByServiceNbr(serviceNbr)
                    val contract = contractRepository.findByContractNbr(contractNbr).orElseThrow {
                        error("Contract doesn't exist. Contract No: $contractNbr")
                    }

                    val asset = assetRepository.findBySerialNbr(assetSerialNo).orElseThrow {
                        error("Asset doesn't exist. Sr No: $assetSerialNo")
                    }

                    if (optionalService.isPresent) {
                        serviceRepository.save(optionalService.get().toUpdateModel(modifiedBy, serviceRecord, asset.id, contract.id))
                    } else {
                        serviceRepository.save(serviceRecord.toModel(modifiedBy, asset.id, contract.id))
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

    private fun validateRecord(serviceRecord: ServiceRecord): Boolean {
        val errorMessage = StringBuilder()
        try {
            if(serviceRecord.serviceNbr.isNullOrBlank()){
                errorMessage.append("Service Nbr field can't be left blank")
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