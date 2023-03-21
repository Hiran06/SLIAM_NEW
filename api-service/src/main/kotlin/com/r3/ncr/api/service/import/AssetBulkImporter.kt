package com.r3.ncr.api.service.import

import com.r3.ncr.api.dto.ImportExecutionResponse
import com.r3.ncr.api.exception.RecordValidationFailedException
import com.r3.ncr.api.model.Site
import com.r3.ncr.api.model.enum.AssetType
import com.r3.ncr.api.repository.AssetRepository
import com.r3.ncr.api.repository.ContractRepository
import com.r3.ncr.api.repository.CustomerRepository
import com.r3.ncr.api.repository.SiteRepository
import com.r3.ncr.api.service.import.data.AssetRecord
import com.r3.ncr.api.service.import.data.toModel
import com.r3.ncr.api.service.import.data.toUpdatedModel
import com.r3.ncr.api.utils.ImpexUtil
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
class AssetBulkImporter(private val assetRepository: AssetRepository, private val customerRepository: CustomerRepository, private val contractRepository: ContractRepository, private val siteRepository: SiteRepository) : BaseBulkImporter() {
    private val logger: Logger = LoggerFactory.getLogger(AssetBulkImporter::class.java)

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
                val assetType = AssetType.valueOf(csvRecord.get(0))
                val itemInstance = csvRecord.get(1)
                val manufacturer = csvRecord.get(2)
                val productId = csvRecord.get(3)
                val serialNbr = csvRecord.get(4)
                val softwareKeyId = csvRecord.get(5)
                val owner = csvRecord.get(6)
                val isRetired = ImpexUtil.toBooleanVal(csvRecord.get(7))
                val customerNo = csvRecord.get(8)
                val ncrSiteID = csvRecord.get(9)
                val atDestination = ImpexUtil.toBooleanVal(csvRecord.get(10))
                val services = ImpexUtil.splitToArray(csvRecord.get(11))
                val assetRecord = AssetRecord(assetType, itemInstance, manufacturer, productId, serialNbr, softwareKeyId, owner, isRetired, customerNo, ncrSiteID, atDestination, services)

                if(validateRecord(assetRecord)){
                    var site: Site? = null

                    val customer = customerRepository.findByCustomerNbr(customerNo).orElseThrow {
                        error("Customer doesn't exist. customerNo: $customerNo")
                    }

                    if(ncrSiteID.isNotEmpty()){
                        val optionalSite = siteRepository.findByNcrSiteId(ncrSiteID)
                        site = optionalSite.get()
                    }

                    val optionalAsset = assetRepository.findBySerialNbr(serialNbr)
                    if (optionalAsset.isPresent) {
                        assetRepository.save(optionalAsset.get().toUpdatedModel(modifiedBy, AssetStatus.Initialized, assetRecord, customer, site))
                    } else {
                        assetRepository.save(assetRecord.toModel(UUID.randomUUID().toString(), modifiedBy, AssetStatus.Initialized, customer, site))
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

    private fun validateRecord(assetRecord: AssetRecord): Boolean {
        val errorMessage = StringBuilder()
        try {
            if(assetRecord.serialNbr.isNullOrBlank()){
                errorMessage.append("Serial Nbr field can't be left blank")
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