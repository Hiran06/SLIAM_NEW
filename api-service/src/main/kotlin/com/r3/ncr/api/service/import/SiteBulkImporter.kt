package com.r3.ncr.api.service.import

import com.r3.ncr.api.dto.ImportExecutionResponse
import com.r3.ncr.api.enums.FileUploadStatus
import com.r3.ncr.api.exception.RecordValidationFailedException
import com.r3.ncr.api.model.enum.SiteStatus
import com.r3.ncr.api.repository.CustomerRepository
import com.r3.ncr.api.repository.SiteRepository
import com.r3.ncr.api.service.import.data.SiteRecord
import com.r3.ncr.api.service.import.data.toModel
import com.r3.ncr.api.service.import.data.toUpdatedModel
import com.r3.ncr.api.utils.ImpexUtil
import com.r3.ncr.cordapp.flows.toBooleanVal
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

@Component
class SiteBulkImporter(private val siteRepository: SiteRepository, private val customerRepository: CustomerRepository) : BaseBulkImporter() {
    private val logger: Logger = LoggerFactory.getLogger(this::class.java)

    override fun processImportFile(modifiedBy: String, importFile: File, summaryFile: File, fileId: String): ImportExecutionResponse {
        val inputStream = FileInputStream(importFile)
        val inBufferedReader = inputStream.bufferedReader()

        val outputStream = FileOutputStream(summaryFile)
        val outBufferedWriter = outputStream.bufferedWriter()
        prepareSummaryHeader(inBufferedReader, outBufferedWriter, 5) //To Skip Source Headers & write

        val csvParser = CSVParser(inBufferedReader, CSVFormat.DEFAULT)
        var successCount = 0
        var failedCount = 0
        val startTimeStamp = LocalDateTime.now()
        for (csvRecord in csvParser) {
            var executionStatus = false
            var executionSummary = "N/A"
            try {
                val ncrSiteId = csvRecord.get(0)
                val customerNbr = csvRecord.get(1)
                val siteName = csvRecord.get(2)
                val originalCorp = csvRecord.get(3)
                val branchNo = csvRecord.get(4)
                val siteStatus = SiteStatus.valueOf(if(csvRecord.get(5).isNullOrBlank()) SiteStatus.UnVerified.name else csvRecord.get(5))
                val sitePulse = csvRecord.get(6).toBooleanVal()
                val siteDuns = csvRecord.get(7)
                val addressLine1 = csvRecord.get(8)
                val addressLine2 = csvRecord.get(9)
                val city = csvRecord.get(10)
                val state = csvRecord.get(11)
                val province = csvRecord.get(12)
                val postalCode = csvRecord.get(13)
                val county = csvRecord.get(14)
                val country = csvRecord.get(15)
                val (latitude, longitude) = ImpexUtil.splitToArray(csvRecord.get(16), ",")
                val serviceLocationCode = csvRecord.get(17)
                val siteUsage = csvRecord.get(18)
                val channelOrgCode = csvRecord.get(19)
                val sitePrefLang = csvRecord.get(20)

                val siteRecord = SiteRecord(
                    siteNbr = ncrSiteId,
                    customerNbr = customerNbr,
                    siteName = siteName,
                    branchNo = branchNo,
                    siteStatus = siteStatus,
                    addressLine1 = addressLine1,
                    addressLine2 = addressLine2,
                    city = city,
                    state = state,
                    province = province,
                    postalCode = postalCode,
                    county = county,
                    country = country,
                    latitude = latitude,
                    longitude = longitude,
                    originalCorp = originalCorp,
                    sitePulse = sitePulse,
                    siteDuns = siteDuns,
                    serviceLocationCode = serviceLocationCode,
                    siteUsage = siteUsage,
                    channelOrgCode = channelOrgCode,
                    sitePrefLang = sitePrefLang
                )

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
            csvParser.close()
        } catch (e: Exception) {
            logger.info("Failed during file resource release" + e.cause + " "+e.cause?.cause)
        }

        return ImportExecutionResponse(
            FileUploadStatus.Completed,
            successCount,
            failedCount,
            startTimeStamp,
            Duration.between(startTimeStamp, LocalDateTime.now()).toMillis(),
            FileUploadStatus.Completed.name
        )
    }

    private fun validateRecord(siteRecord: SiteRecord): Boolean {
        val errorMessage = StringBuilder()
        try {
            if(siteRecord.siteNbr.isNullOrBlank()){
                errorMessage.append(" # NCR SiteId field can't be left blank")
            }
        } catch(e: Exception){
            throw RecordValidationFailedException(" # Record validation failed")
        }

        if(errorMessage.isNotBlank()){
            throw RecordValidationFailedException(errorMessage.toString())
        }
        return true
    }

}