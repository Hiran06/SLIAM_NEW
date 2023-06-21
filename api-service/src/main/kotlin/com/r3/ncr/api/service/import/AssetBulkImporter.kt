package com.r3.ncr.api.service.import

import com.r3.ncr.api.client.dto.toAssetData
import com.r3.ncr.api.dto.ImportExecutionResponse
import com.r3.ncr.api.enums.FileUploadStatus
import com.r3.ncr.api.exception.RecordValidationFailedException
import com.r3.ncr.api.extensions.formatMessage
import com.r3.ncr.api.model.Entitlement
import com.r3.ncr.api.model.enum.AssetType
import com.r3.ncr.api.repository.AssetRepository
import com.r3.ncr.api.repository.CustomerRepository
import com.r3.ncr.api.repository.SiteRepository
import com.r3.ncr.api.service.AssetService
import com.r3.ncr.api.service.import.data.AssetRecord
import com.r3.ncr.api.service.import.data.toModel
import com.r3.ncr.api.service.import.data.toUpdatedModel
import com.r3.ncr.api.utils.ImpexUtil
import com.r3.ncr.cordapp.flows.toBooleanVal
import com.r3.ncr.cordapp.states.asset.AssetStatus
import org.apache.commons.csv.CSVFormat
import org.apache.commons.csv.CSVParser
import org.apache.commons.csv.CSVPrinter
import org.slf4j.Logger
import org.slf4j.LoggerFactory
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.stereotype.Component
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.time.Duration
import java.time.LocalDateTime
import java.util.*


@Component
class AssetBulkImporter(
    private val assetService: AssetService,
    private val assetRepository: AssetRepository,
    private val customerRepository: CustomerRepository,
    private val siteRepository: SiteRepository
) : BaseBulkImporter() {
    private val logger: Logger = LoggerFactory.getLogger(AssetBulkImporter::class.java)

    override fun processImportFile(
        modifiedBy: String,
        importFile: File,
        summaryFile: File,
        fileId: String
    ): ImportExecutionResponse {
        var successCount = 0
        var failedCount = 0
        val startTimeStamp = LocalDateTime.now()

        importFile.bufferedReader().use { inBufferedReader ->
            summaryFile.bufferedWriter().use { outBufferedWriter ->
                prepareSummaryHeader(inBufferedReader, outBufferedWriter, 5) //To Skip Source Headers & write

                CSVParser(
                    inBufferedReader,
                    CSVFormat.Builder.create().build()
                ).use { csvParser ->
                    CSVPrinter(outBufferedWriter, CSVFormat.Builder.create().build()).use { csvPrinter ->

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
                                val isRetired = csvRecord.get(7).toBooleanVal()
                                val customerNo = csvRecord.get(8)
                                val ncrSiteID = csvRecord.get(9)
                                val atDestination = csvRecord.get(10).toBooleanVal()
                                val serviceList = ImpexUtil.splitToList(csvRecord.get(11))
                                val scanLatitude = csvRecord.get(12)
                                val scanLongitude = csvRecord.get(13)
                                val assetRecord = AssetRecord(
                                    assetType = assetType,
                                    itemInstanceNbr = itemInstance,
                                    manufacturer = manufacturer,
                                    productId = productId,
                                    serialNbr = serialNbr,
                                    softwareKeyId = softwareKeyId,
                                    owner = owner,
                                    retired = isRetired,
                                    customerNbr = customerNo,
                                    siteNbr = ncrSiteID,
                                    atDestination = atDestination,
                                    services = serviceList,
                                    scanLatitude = scanLatitude,
                                    scanLongitude = scanLongitude
                                )

                                if (validateRecord(assetRecord)) {
                                    val customer = customerRepository.findByCustomerNbr(assetRecord.customerNbr!!)
                                        ?: throw DataIntegrityViolationException("Customer either deleted or doesn't exists with customerNbr ${assetRecord.customerNbr}")

                                    val site = if (!assetRecord.siteNbr.isNullOrBlank()) {
                                        siteRepository.findByNcrSiteId(assetRecord.siteNbr!!)
                                    } else null

                                    val asset = assetRepository.findByItemInstance(itemInstance)
                                    if (asset != null) {
                                        val entitlementSet = assetRecord.services.map {
                                            Entitlement(
                                                serviceNbr = it,
                                                assetId = asset.id
                                            )
                                        }.toMutableSet()
                                        val updatedAsset = asset.toUpdatedModel(
                                            modifiedBy,
                                            AssetStatus.Updated,
                                            assetRecord,
                                            customer,
                                            site,
                                            entitlementSet,
                                            fileId
                                        )
                                        assetService.onLedgerAssetCreateUpdate(
                                            updatedAsset.toAssetData(),
                                            updatedAsset,
                                            asset.id!!
                                        )
                                    } else {
                                        val assetId = UUID.randomUUID().toString()
                                        val entitlementSet =
                                            assetRecord.services.map { Entitlement(serviceNbr = it, assetId = assetId) }
                                                .toMutableSet()
                                        val modifiedAsset = assetRecord.toModel(
                                            assetId,
                                            modifiedBy,
                                            AssetStatus.Initialized,
                                            customer,
                                            site!!,
                                            entitlementSet,
                                            fileId
                                        )
                                        assetService.onLedgerAssetCreateUpdate(modifiedAsset.toAssetData(), modifiedAsset, modifiedAsset.id!!)
                                    }

                                    executionStatus = true
                                    successCount++
                                } else {
                                    failedCount++
                                }
                            } catch (e: Exception) {
                                failedCount++
                                executionSummary = "Cause: " + e.message + " # " + (e.cause?.let{it.toString() + (it.cause?:"") }?: "")
                                logger.info("Record failed: Cause: " + e.formatMessage())
                            }
                            csvPrinter.printRecord(
                                *csvRecord.toList().toTypedArray(),
                                (if (executionStatus) "Success" else "Fail"),
                                executionSummary
                            )
                        }
                    }
                }
            }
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
            if (assetRecord.itemInstanceNbr.isNullOrBlank()) {
                errorMessage.append(" # Serial Nbr field can't be left blank")
            }

            if (assetRecord.productId.isNullOrBlank()) {
                errorMessage.append(" # Serial Nbr field can't be left blank")
            }

            if (assetRecord.serialNbr.isNullOrBlank()) {
                errorMessage.append(" # Serial Nbr field can't be left blank")
            }

            if (!assetRecord.customerNbr.isNullOrBlank() && customerRepository.findByCustomerNbr(assetRecord.customerNbr!!) == null) {
                errorMessage.append(" # Customer Nbr ${assetRecord.customerNbr} is not available. Try uploading Customer datasheet first")
            }

        } catch (e: Exception) {
            throw RecordValidationFailedException(" # Record validation failed")
        }

        if (errorMessage.isNotBlank()) {
            throw RecordValidationFailedException(errorMessage.toString())
        }
        return true
    }

}