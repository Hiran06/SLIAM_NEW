package com.r3.ncr.api.service.import

import com.r3.ncr.api.dto.ImportExecutionResponse
import com.r3.ncr.api.exception.AssetNotExistException
import com.r3.ncr.api.exception.ContractNotExistException
import com.r3.ncr.api.exception.RecordValidationFailedException
import com.r3.ncr.api.exception.SiteNotExistException
import com.r3.ncr.api.model.Service
import com.r3.ncr.api.model.enum.ServiceCategory
import com.r3.ncr.api.repository.AssetRepository
import com.r3.ncr.api.repository.ContractRepository
import com.r3.ncr.api.repository.ServiceRepository
import com.r3.ncr.api.repository.SiteRepository
import com.r3.ncr.api.service.import.data.ContractRecord
import com.r3.ncr.api.service.import.data.ServiceRecord
import com.r3.ncr.api.service.import.data.toModel
import com.r3.ncr.api.service.import.data.toUpdateModel
import org.apache.commons.csv.CSVFormat
import org.apache.commons.csv.CSVParser
import org.springframework.stereotype.Component
import java.io.File
import java.io.FileInputStream
import java.io.InputStream
import java.time.Duration
import java.time.LocalDateTime
import java.util.*

@Component
class ServiceBulkImporter(private val serviceRepository: ServiceRepository, private val contractRepository: ContractRepository,private val assetRepository: AssetRepository) : BaseBulkImporter() {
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
                val serviceDesc = csvRecord.get(2)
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
                        serviceRepository.save(optionalService.get().toUpdateModel(modifiedBy, serviceRecord, asset, contract))
                    } else {
                        serviceRepository.save(serviceRecord.toModel(UUID.randomUUID().toString(), modifiedBy, asset, contract))
                    }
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