package com.r3.ncr.api.service.import

import com.r3.ncr.api.dto.ImportExecutionResponse
import com.r3.ncr.api.enums.FileUploadStatus
import com.r3.ncr.api.events.EventPublisher
import com.r3.ncr.api.exception.RecordValidationFailedException
import com.r3.ncr.api.extensions.formatMessage
import com.r3.ncr.api.repository.AssetRepository
import com.r3.ncr.api.service.import.data.AssetRecord
import com.r3.ncr.api.service.import.data.toUpdatedLocationModel
import org.apache.commons.csv.CSVFormat
import org.apache.commons.csv.CSVParser
import org.slf4j.Logger
import org.slf4j.LoggerFactory
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.stereotype.Component
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.time.Duration
import java.time.LocalDateTime


@Component
class AssetGeotagScanBulkImporter(private val assetRepository: AssetRepository,
                                  private val eventPublisher: EventPublisher) : BaseBulkImporter() {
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
                val siteNbr = csvRecord.get(4)
                val serialNbr = csvRecord.get(5)
                val productId = csvRecord.get(6)
                val scanLatitude = csvRecord.get(7)
                val scanLongitude = csvRecord.get(8)
                val customerNbr = csvRecord.get(11)

                val assetRecord = AssetRecord(
                    serialNbr = serialNbr,
                    productId = productId,
                    scanLatitude = scanLatitude,
                    scanLongitude = scanLongitude,
                    siteNbr = siteNbr,
                    customerNbr = customerNbr
                )

                if(validateRecord(assetRecord)){
                    val asset = assetRepository.findByProductIdAndSerialNbr(productId, serialNbr)
                        ?: throw DataIntegrityViolationException("Asset[ProductId: $productId, SerialNbr: $serialNbr] does not exist")
                    val updatedAsset = asset.toUpdatedLocationModel(
                        modifiedBy = modifiedBy,
                        scanLatitude = assetRecord.scanLatitude!!,
                        scanLongitude = assetRecord.scanLongitude!!
                    )
                    assetRepository.saveAndFlush(updatedAsset)
                    eventPublisher.publishAssetAuditEvent(updatedAsset.id!!)
                    executionStatus = true
                    successCount++
                }else{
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
            if(assetRecord.serialNbr.isNullOrEmpty()){
                errorMessage.append(" # Serial Nbr field can't be left blank")
            }

            if(assetRecord.productId.isNullOrEmpty()){
                errorMessage.append(" # ProductId field can't be left blank")
            }

            if(assetRecord.scanLatitude.isNullOrBlank()){
                errorMessage.append(" # ScanLatitude field can not be left blank")
            }

            if(assetRecord.scanLongitude.isNullOrBlank()){
                errorMessage.append(" # ScanLongitude field can not be left blank")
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