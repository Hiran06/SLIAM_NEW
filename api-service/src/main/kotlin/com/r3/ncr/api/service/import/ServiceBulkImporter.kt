package com.r3.ncr.api.service.import

import com.r3.ncr.api.dto.ImportExecutionResponse
import com.r3.ncr.api.exception.AssetNotExistException
import com.r3.ncr.api.exception.ContractNotExistException
import com.r3.ncr.api.exception.SiteNotExistException
import com.r3.ncr.api.model.Service
import com.r3.ncr.api.model.enum.ServiceCategory
import com.r3.ncr.api.repository.AssetRepository
import com.r3.ncr.api.repository.ContractRepository
import com.r3.ncr.api.repository.ServiceRepository
import com.r3.ncr.api.repository.SiteRepository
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
                val serviceCategory = csvRecord.get(1)
                val serviceDesc = csvRecord.get(2)
                val contractNbr = csvRecord.get(3)
                val assetSerialNo = csvRecord.get(4)

                val optionalService = serviceRepository.findByServiceNbr(serviceNbr)
                val optionalContract = contractRepository.findByContractNbr(contractNbr)
                val optionalAsset = assetRepository.findBySerialNbr(assetSerialNo)

                if(!optionalContract.isPresent) throw ContractNotExistException("Contract doesn't exist. Contract No: $contractNbr")
                if(!optionalAsset.isPresent) throw AssetNotExistException("Asset doesn't exist. Sr No: $assetSerialNo")

                if (optionalService.isPresent) {
                    val service = optionalService.get()
                    serviceRepository.save(
                        service.copy(
                            serviceCategory = ServiceCategory.valueOf(serviceCategory),
                            serviceDesc = serviceDesc,
                            contract = optionalContract.get(),
                            asset = optionalAsset.get(),
                            updatedBy = modifiedBy,
                            updatedAt = LocalDateTime.now()
                        )
                    )
                    successCount++
                } else {
                    val uuid = UUID.randomUUID().toString()
                    val service = Service(
                        id = uuid,
                        serviceNbr = serviceNbr,
                        serviceCategory = ServiceCategory.valueOf(serviceCategory),
                        serviceDesc = serviceDesc,
                        contract = optionalContract.get(),
                        asset = optionalAsset.get(),
                        createdBy = modifiedBy,
                        updatedBy = modifiedBy,
                        createdAt = LocalDateTime.now(),
                        updatedAt = LocalDateTime.now()
                    )
                    serviceRepository.save(service)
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