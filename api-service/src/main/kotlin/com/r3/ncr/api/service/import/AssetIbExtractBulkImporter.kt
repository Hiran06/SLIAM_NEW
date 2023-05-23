package com.r3.ncr.api.service.import

import com.r3.ncr.api.dto.ImportExecutionResponse
import com.r3.ncr.api.enums.FileUploadStatus
import com.r3.ncr.api.exception.RecordValidationFailedException
import com.r3.ncr.api.extensions.formatMessage
import com.r3.ncr.api.extensions.toLocalDateTime
import com.r3.ncr.api.model.Entitlement
import com.r3.ncr.api.model.enum.AssetType
import com.r3.ncr.api.repository.AssetRepository
import com.r3.ncr.api.repository.CustomerRepository
import com.r3.ncr.api.repository.SiteRepository
import com.r3.ncr.api.service.AssetService
import com.r3.ncr.api.service.import.data.AssetRecord
import com.r3.ncr.api.service.import.data.toModel
import com.r3.ncr.api.service.import.data.toUpdatedModel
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
class AssetIbExtractBulkImporter(private val assetService: AssetService,
                                 private val assetRepository: AssetRepository,
                                 private val customerRepository: CustomerRepository,
                                 private val siteRepository: SiteRepository) : BaseBulkImporter() {

    private val logger: Logger = LoggerFactory.getLogger(this::class.java)

    override fun processImportFile(modifiedBy: String, importFile: File, summaryFile: File, fileId: String): ImportExecutionResponse {
        val inputStream = FileInputStream(importFile)
        val inBufferedReader = inputStream.bufferedReader()

        val outputStream = FileOutputStream(summaryFile)
        val outBufferedWriter = outputStream.bufferedWriter()

        prepareSummaryHeader(inBufferedReader, outBufferedWriter, 1) //To Skip Source Headers & write

        val csvParser = CSVParser(inBufferedReader, CSVFormat.DEFAULT)
        var successCount = 0
        var failedCount = 0
        val startTimeStamp = LocalDateTime.now()
        for (csvRecord in csvParser) {
            var executionStatus = false
            var executionSummary = "N/A"
            try {
                val itemInstanceNbr = csvRecord.get(0)
                val productId = csvRecord.get(1)
                val assetDescription = csvRecord.get(2)
                val externalRefNbr = csvRecord.get(8)
                val serialNbr = csvRecord.get(9)
                val customerName = csvRecord.get(24)
                val customerNbr = csvRecord.get(25)
                val siteNbr = csvRecord.get(27)
                val currentSiteNbr = csvRecord.get(29)

                val installedAtAddress = csvRecord.get(30)
                val installedTs = if(!csvRecord.get(31).isNullOrBlank()) csvRecord.get(31).toLocalDateTime(arrayOf("dd-MMM-yyyy")) else null

                val serviceTag = csvRecord.get(47)
                val softwareKeyNbr = csvRecord.get(66)
                val previousCustomerNbr = csvRecord.get(72)
                val previousSiteNbr = csvRecord.get(73)

                val assetRecord = AssetRecord(
                    assetType = AssetType.ATM,
                    itemInstanceNbr = itemInstanceNbr,
                    productId = productId,
                    serialNbr = serialNbr,
                    assetDescription = assetDescription,
                    softwareKeyId = softwareKeyNbr,
                    externalRefNbr = externalRefNbr,
                    customerNbr = customerNbr,
                    siteNbr = currentSiteNbr,
                    serviceTag = serviceTag,
                    installedAtAddress = installedAtAddress,
                    installedTs = installedTs,
                    previousCustomerNbr = previousCustomerNbr,
                    previousSiteNbr = previousSiteNbr
                )

                if(validateRecord(assetRecord)){
                    val customer  = customerRepository.findByCustomerNbr(assetRecord.customerNbr!!).get()
                    val site = siteRepository.findByNcrSiteId(assetRecord.siteNbr!!).get()
                    val asset = assetRepository.findByItemInstance(itemInstanceNbr)
                    if (asset != null) {
                        val updatedAsset = asset.toUpdatedModel(
                            modifiedBy = modifiedBy,
                            status = AssetStatus.Updated,
                            assetRecord = assetRecord,
                            updatedCustomer = customer,
                            updatedSite = site,
                            fileId = fileId
                        )
                        assetService.onLedgerAssetCreateUpdate(updatedAsset, asset.id!!)
                    } else {
                        val assetId = UUID.randomUUID().toString()
                        val entitlementSet = assetRecord.services.map{ Entitlement(null, it, null, assetId) }.toMutableSet()
                        val asset = assetRecord.toModel(assetId, modifiedBy, AssetStatus.Initialized, customer, site, entitlementSet, fileId)
                        assetService.onLedgerAssetCreateUpdate(asset, asset.id!!)
                    }

                    executionStatus = true
                    successCount++
                } else {
                    failedCount++
                }
            } catch (e: Exception) {
                failedCount++
                executionSummary="Cause: " + e.message+" # "+ e.cause + e.cause?.cause
                logger.warn("Record failed: Cause: " + e.formatMessage())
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
            logger.warn("Failed during file resource release" + e.formatMessage())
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
            if(assetRecord.itemInstanceNbr.isNullOrBlank()){
                errorMessage.append(" # Serial Nbr field can't be left blank")
            }

            if(assetRecord.productId.isNullOrBlank()){
                errorMessage.append(" # Serial Nbr field can't be left blank")
            }

            if(!assetRecord.customerNbr.isNullOrBlank() && !customerRepository.findByCustomerNbr(assetRecord.customerNbr!!).isPresent){
                errorMessage.append(" # Customer Nbr ${assetRecord.customerNbr} is not available. Try uploading Customer datasheet first")
            }

            if(!assetRecord.siteNbr.isNullOrBlank() && !siteRepository.findByNcrSiteId(assetRecord.siteNbr!!).isPresent){
                errorMessage.append(" # NCR Site Id ${assetRecord.siteNbr} is not available. Try uploading Site datasheet first")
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