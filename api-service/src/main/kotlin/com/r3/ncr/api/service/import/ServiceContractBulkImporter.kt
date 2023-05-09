package com.r3.ncr.api.service.import

import com.r3.ncr.api.dto.ImportExecutionResponse
import com.r3.ncr.api.enums.FileUploadStatus
import com.r3.ncr.api.exception.RecordValidationFailedException
import com.r3.ncr.api.extensions.toLocalDateTime
import com.r3.ncr.api.model.Entitlement
import com.r3.ncr.api.model.enum.AssetType
import com.r3.ncr.api.model.enum.ContractCategory
import com.r3.ncr.api.repository.AssetRepository
import com.r3.ncr.api.repository.ContractRepository
import com.r3.ncr.api.repository.CustomerRepository
import com.r3.ncr.api.service.ContractService
import com.r3.ncr.api.service.import.data.AssetRecord
import com.r3.ncr.api.service.import.data.ContractRecord
import com.r3.ncr.api.service.import.data.toModel
import com.r3.ncr.api.service.import.data.toUpdatedModel
import com.r3.ncr.api.utils.ImpexUtil
import com.r3.ncr.cordapp.states.ServiceCategory
import com.r3.ncr.cordapp.states.contract.ContractStatus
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
class ServiceContractBulkImporter(private val contractService: ContractService,
                                  private val contractRepository: ContractRepository,
                                  private val customerRepository: CustomerRepository,
                                  private val assetRepository: AssetRepository) : BaseBulkImporter() {
    private val logger: Logger = LoggerFactory.getLogger(ServiceContractBulkImporter::class.java)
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
                val contractCategory = csvRecord.get(16)
                val contractNbr = csvRecord.get(17)
                val contractModifier = csvRecord.get(18)
                val contractStartDate = csvRecord.get(19)
                val contractEndDate = csvRecord.get(20)
                val contractGroup = csvRecord.get(49)

                val customerNbr = csvRecord.get(25)
                val customerName = csvRecord.get(26)

                val serviceType = csvRecord.get(66)
                val serviceCode = csvRecord.get(68)
                val serviceSiteNbr = csvRecord.get(71)
                val siteName = csvRecord.get(72)
                val siteAddress = csvRecord.get(73)
                val siteState = csvRecord.get(78)
                val siteZip = csvRecord.get(79)
                val serviceStatus = csvRecord.get(84)
                val serviceStartDate = csvRecord.get(85)
                val serviceEndDate = csvRecord.get(86)

                val subLineProductId = csvRecord.get(114)
                val subLineStatus = csvRecord.get(115)
                val subLinePreviousSerialNbr = csvRecord.get(116)
                val subLineSerialNbr = csvRecord.get(117)
                val subLineDesc = csvRecord.get(118)
                val subLineItemInstanceNbr = csvRecord.get(119)
                val subLineExternalRefNbr = csvRecord.get(121)
                val subLineInstalledSiteNbr = csvRecord.get(122)
                val subLineServiceTag = csvRecord.get(127)
                val subLineStartDate = csvRecord.get(129)
                val subLineEndDate = csvRecord.get(130)
                val subLineTerminationDate = csvRecord.get(131)
                val subLinePreviousCustomerNbr = csvRecord.get(137)
                val subLinePreviousSiteNbr = csvRecord.get(138)
                val softwareKeyId = csvRecord.get(193)

                val contractRecord = ContractRecord(contractNbr, ContractCategory.service, customerNbr, null, ContractStatus.Initialized, contractStartDate.toLocalDateTime().toLocalDate(), contractEndDate.toLocalDateTime().toLocalDate())
                val assetRecord = AssetRecord(AssetType.ATM, subLineItemInstanceNbr, null, subLineProductId, subLineSerialNbr,
                    softwareKeyId, null, false, customerNbr, "", serviceSiteNbr, false,
                    emptyList(), null, null)

                //TODO:: Based on field confirmation in MCN Import File, further upload task development taken care accordingly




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

    private fun validateRecord(contractRecord: ContractRecord): Boolean {
        val errorMessage = StringBuilder()
        try {
            if(contractRecord.contractNbr.isNullOrBlank()){
                errorMessage.append(" # Contract Nbr field can't be left blank")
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