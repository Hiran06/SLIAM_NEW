package com.r3.ncr.api.service.import

import com.r3.ncr.api.controller.CustomerController
import com.r3.ncr.api.dto.ImportExecutionResponse
import com.r3.ncr.api.exception.CustomerNotFoundException
import com.r3.ncr.api.exception.RecordValidationFailedException
import com.r3.ncr.api.model.Site
import com.r3.ncr.api.model.enum.SiteStatus
import com.r3.ncr.api.repository.CustomerRepository
import com.r3.ncr.api.repository.SiteRepository
import com.r3.ncr.api.service.import.data.CustomerRecord
import com.r3.ncr.api.service.import.data.SiteRecord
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
import java.io.InputStream
import java.time.Duration
import java.time.LocalDateTime
import java.util.*

@Component
class SiteBulkImporter(private val siteRepository: SiteRepository, private val customerRepository: CustomerRepository) : BaseBulkImporter() {
    private val logger: Logger = LoggerFactory.getLogger(SiteBulkImporter::class.java)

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
                val ncrSiteId = csvRecord.get(0)
                val customerNbr = csvRecord.get(1)
                val siteName = csvRecord.get(2)
                val originalCorp = csvRecord.get(3)
                val branchNo = csvRecord.get(4)
                val siteStatus = SiteStatus.valueOf(csvRecord.get(5))
                val sitePulse = ImpexUtil.toBooleanVal(csvRecord.get(6))
                val siteDuns = csvRecord.get(7)
                val addressLine1 = csvRecord.get(8)
                val addressLine2 = csvRecord.get(9)
                val city = csvRecord.get(10)
                val state = csvRecord.get(11)
                val province = csvRecord.get(12)
                val postalCode = csvRecord.get(13)
                val county = csvRecord.get(14)
                val country = csvRecord.get(15)
                val geoTag = csvRecord.get(16)
                val serviceLocationCode = csvRecord.get(17)
                val siteUsage = csvRecord.get(18)
                val channelOrgCode = csvRecord.get(19)
                val sitePrefLang = csvRecord.get(20)

                val siteRecord = SiteRecord(ncrSiteId, customerNbr, siteName, originalCorp, branchNo, siteStatus, sitePulse, siteDuns,addressLine1, addressLine2, city, state, province, postalCode,county, country, geoTag, serviceLocationCode, siteUsage, channelOrgCode, sitePrefLang)

                if(validateRecord(siteRecord)){
                    val optionalSite = siteRepository.findByNcrSiteId(ncrSiteId)

                    val customer = customerRepository.findByCustomerNbr(customerNbr).orElseThrow {
                        error("No Such Customer Exist: $customerNbr")
                    }

                    if (optionalSite.isPresent) {
                        siteRepository.save(optionalSite.get().toUpdatedModel(modifiedBy, siteRecord, customer))
                    } else {
                        siteRepository.save(siteRecord.toModel(modifiedBy, customer))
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

    private fun validateRecord(siteRecord: SiteRecord): Boolean {
        val errorMessage = StringBuilder()
        try {
            if(siteRecord.ncrSiteId.isNullOrBlank()){
                errorMessage.append("NCR SiteId field can't be left blank")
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