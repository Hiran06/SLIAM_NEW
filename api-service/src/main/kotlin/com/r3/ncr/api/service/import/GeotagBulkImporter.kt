package com.r3.ncr.api.service.import

import com.r3.ncr.api.dto.ImportExecutionResponse
import com.r3.ncr.api.enums.FileUploadStatus
import com.r3.ncr.api.exception.RecordValidationFailedException
import com.r3.ncr.api.model.Customer
import com.r3.ncr.api.model.Entitlement
import com.r3.ncr.api.model.ServiceProvider
import com.r3.ncr.api.model.Site
import com.r3.ncr.api.model.enum.AssetType
import com.r3.ncr.api.repository.AssetRepository
import com.r3.ncr.api.repository.CustomerRepository
import com.r3.ncr.api.repository.ServiceProviderRepository
import com.r3.ncr.api.repository.SiteRepository
import com.r3.ncr.api.service.AssetAuditService
import com.r3.ncr.api.service.AssetService
import com.r3.ncr.api.service.import.data.AssetRecord
import com.r3.ncr.api.service.import.data.toModel
import com.r3.ncr.api.service.import.data.toUpdatedModel
import com.r3.ncr.api.utils.ImpexUtil
import com.r3.ncr.cordapp.flows.toBooleanVal
import com.r3.ncr.cordapp.states.ServiceCategory
import com.r3.ncr.cordapp.states.asset.AssetStatus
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
class GeotagBulkImporter(private val assetService: AssetService,
                         private val assetRepository: AssetRepository,
                         private val customerRepository: CustomerRepository,
                         private val siteRepository: SiteRepository) : BaseBulkImporter() {
    private val logger: Logger = LoggerFactory.getLogger(GeotagBulkImporter::class.java)

    override fun processImportFile(modifiedBy: String, importFile: File, summaryFile: File, fileId: String): ImportExecutionResponse {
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
                val subLineName = csvRecord.get(6)
                val latitude = csvRecord.get(7)
                val longitude = csvRecord.get(8)
                val accuracy = csvRecord.get(9)
                //TODO:: update the respective columns in the table



                executionStatus = true
                successCount++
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
            FileUploadStatus.Completed,
            successCount,
            failedCount,
            startTimeStamp,
            Duration.between(startTimeStamp, LocalDateTime.now()).toMillis(),
            FileUploadStatus.Completed.name
        )
    }

    private fun validateRecord(assetRecord: AssetRecord): Boolean {
        val errorMessage = StringBuilder()
        try {
            if(assetRecord.serialNbr.isBlank()){
                errorMessage.append(" # Serial Nbr field can't be left blank")
            }

            if(!assetRecord.customerNbr.isNullOrBlank() && !customerRepository.findByCustomerNbr(assetRecord.customerNbr!!).isPresent){
                errorMessage.append(" # Customer Nbr ${assetRecord.customerNbr} is not available. Try uploading Customer datasheet first")
            }

            /*if(!assetRecord.ncrSiteId.isNullOrBlank() && !siteRepository.findByNcrSiteId(assetRecord.ncrSiteId!!).isPresent){
                errorMessage.append(" # NCR Site Id ${assetRecord.ncrSiteId} is not available. Try uploading Site datasheet first")
            }*/
        } catch(e: Exception){
            throw RecordValidationFailedException(" # Record validation failed")
        }

        if(errorMessage.isNotBlank()){
            throw RecordValidationFailedException(errorMessage.toString())
        }
        return true
    }

}