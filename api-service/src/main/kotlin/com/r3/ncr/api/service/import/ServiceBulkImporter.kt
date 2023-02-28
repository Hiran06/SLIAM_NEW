package com.r3.ncr.api.service.import

import com.r3.ncr.api.dto.ImportExecutionResponse
import com.r3.ncr.api.exception.ContractNotExistException
import com.r3.ncr.api.exception.SiteNotExistException
import com.r3.ncr.api.model.Service
import com.r3.ncr.api.model.enum.ServiceCategory
import com.r3.ncr.api.repository.ContractRepository
import com.r3.ncr.api.repository.ServiceRepository
import com.r3.ncr.api.repository.SiteRepository
import org.apache.commons.csv.CSVFormat
import org.apache.commons.csv.CSVParser
import org.springframework.stereotype.Component
import java.io.InputStream
import java.time.Duration
import java.time.LocalDateTime
import java.util.*

@Component
class ServiceBulkImporter(private val serviceRepository: ServiceRepository, private val contractRepository: ContractRepository,private val siteRepository: SiteRepository) : BaseBulkImporter() {
    override fun processImportFile(modifiedBy: String, inputStream: InputStream): ImportExecutionResponse {
        val bufferedReader = inputStream.bufferedReader()
        val csvParser = CSVParser(bufferedReader, CSVFormat.DEFAULT, 0, 4)
        var newCount: Int = 0
        var updateCount: Int = 0
        var failedCount: Int = 0
        val startTimeStamp = LocalDateTime.now()
        for (csvRecord in csvParser) {
            try {
                val serviceNbr = csvRecord.get(0)
                val serviceCategory = csvRecord.get(1)
                val serviceDesc = csvRecord.get(2)
                val contractNbr = csvRecord.get(3)
                val ncrSiteId = csvRecord.get(4)

                val optionalService = serviceRepository.findByServiceNbr(serviceNbr)
                val optionalContract = contractRepository.findByContractNbr(contractNbr)
                val optionalSite = siteRepository.findByNcrSiteId(ncrSiteId)

                if(!optionalContract.isPresent) throw ContractNotExistException("Contract doesn't exist. Contract No: $contractNbr")

                if(!optionalSite.isPresent) throw SiteNotExistException("Site doesn't exist. NCR Site Id: $ncrSiteId")

                if (optionalService.isPresent) {
                    val service = optionalService.get()
                    serviceRepository.save(
                        service.copy(
                            serviceCategory = ServiceCategory.valueOf(serviceCategory),
                            serviceDesc = serviceDesc,
                            contract = optionalContract.get(),
                            site = optionalSite.get(),
                            updatedBy = modifiedBy,
                            updatedAt = LocalDateTime.now()
                        )
                    )
                    updateCount++
                } else {
                    val uuid = UUID.randomUUID().toString()
                    val service = Service(
                        id = uuid,
                        serviceNbr = serviceNbr,
                        serviceCategory = ServiceCategory.valueOf(serviceCategory),
                        serviceDesc = serviceDesc,
                        contract = optionalContract.get(),
                        site = optionalSite.get(),
                        createdBy = modifiedBy,
                        updatedBy = modifiedBy,
                        createdAt = LocalDateTime.now(),
                        updatedAt = LocalDateTime.now()
                    )
                    serviceRepository.save(service)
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