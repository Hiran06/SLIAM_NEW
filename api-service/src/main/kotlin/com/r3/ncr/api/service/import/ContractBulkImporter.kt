package com.r3.ncr.api.service.import

import com.r3.ncr.api.dto.ImportExecutionResponse
import com.r3.ncr.api.enums.FileUploadStatus
import com.r3.ncr.api.exception.RecordValidationFailedException
import com.r3.ncr.api.extensions.formatMessage
import com.r3.ncr.api.extensions.toLocalDateTime
import com.r3.ncr.api.model.ContractAssets
import com.r3.ncr.api.model.Entitlement
import com.r3.ncr.api.repository.AssetRepository
import com.r3.ncr.api.repository.ContractRepository
import com.r3.ncr.api.repository.CustomerRepository
import com.r3.ncr.api.service.ContractService
import com.r3.ncr.api.service.import.data.ContractRecord
import com.r3.ncr.api.service.import.data.toModel
import com.r3.ncr.api.service.import.data.toUpdatedModel
import com.r3.ncr.api.utils.ImpexUtil
import com.r3.ncr.cordapp.states.asset.AssetMcnStatus
import com.r3.ncr.cordapp.states.contract.ContractStatus
import org.apache.commons.csv.CSVFormat
import org.apache.commons.csv.CSVParser
import org.apache.commons.csv.CSVPrinter
import org.slf4j.Logger
import org.slf4j.LoggerFactory
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.stereotype.Component
import java.io.File
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.util.*

@Component
class ContractBulkImporter(
    private val contractService: ContractService,
    private val contractRepository: ContractRepository,
    private val customerRepository: CustomerRepository,
    private val assetRepository: AssetRepository
) : BaseBulkImporter() {
    private val logger: Logger = LoggerFactory.getLogger(this::class.java)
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
                                val contractNbr = csvRecord.get(0)
                                val contractModifier = csvRecord.get(1)
                                val customerNo = csvRecord.get(2)
                                val status = ContractStatus.valueOf(csvRecord.get(3))
                                val startDate = csvRecord.get(4).toLocalDateTime()
                                val endDate = csvRecord.get(5).toLocalDateTime()
                                val assets = ImpexUtil.splitToList(csvRecord.get(6))
                                val serviceList = ImpexUtil.splitToList(csvRecord.get(7))

                                val contractRecord = ContractRecord(
                                    contractNbr = contractNbr,
                                    contractModifier = contractModifier,
                                    customerNbr = customerNo,
                                    contractStatus = status,
                                    contractStartDate = startDate.toLocalDate(),
                                    contractEndDate = endDate.toLocalDate(),
                                    assets = assets,
                                    services = serviceList
                                )

                                if (validateRecord(contractRecord)) {
                                    val customer = customerRepository.findByCustomerNbr(contractRecord.customerNbr!!)
                                        ?: throw DataIntegrityViolationException("Customer either deleted or doesn't exists with customerNbr ${contractRecord.customerNbr}")

                                    var contract = contractRepository.findByContractNbr(contractNbr)
                                    val assetSet = assets.mapNotNull { assetRepository.findByItemInstance(it) }.map { asset ->
                                        ContractAssets(
                                            assetId = asset.id!!,
                                            createdAt = LocalDateTime.now(),
                                            status = AssetMcnStatus.ACTIVE,
                                            recent = true,
                                            fileId = fileId,
                                            endDate = endDate.toLocalDate(),
                                            updatedBy = modifiedBy
                                        )
                                    }.toMutableSet()

                                    if (contract != null) {
                                        val entitlementSet = contractRecord.services.map {
                                            Entitlement(
                                                serviceNbr = it,
                                                contractId = contract!!.id
                                            )
                                        }.toMutableSet()

                                        contract = contract.toUpdatedModel(
                                            modifiedBy = modifiedBy,
                                            status = ContractStatus.ACTIVE,
                                            contractRecord = contractRecord,
                                            contractAssets = assetSet,
                                            entitlements = entitlementSet,
                                            fileId = fileId
                                        )

                                        contractService.onLedgerContractCreateUpdate(contract, contract.id!!)
                                    } else {
                                        val contractID = UUID.randomUUID().toString()
                                        val entitlementSet = contractRecord.services.map {
                                            Entitlement(
                                                serviceNbr = it,
                                                contractId = contractID
                                            )
                                        }.toMutableSet()
                                        contract = contractRecord.toModel(
                                            id = contractID,
                                            createdBy = modifiedBy,
                                            customer = customer,
                                            contractAssets = assetSet,
                                            entitlements = entitlementSet,
                                            fileId = fileId
                                        )
                                        contractService.onLedgerContractCreateUpdate(contract, contract.id!!)
                                    }

                                    executionStatus = true
                                    successCount++
                                } else {
                                    failedCount++
                                }
                            } catch (e: Exception) {
                                failedCount++
                                executionSummary = "Cause: " + e.message + " # " + e.cause + e.cause?.cause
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

    private fun validateRecord(contractRecord: ContractRecord): Boolean {
        val errorMessage = StringBuilder()
        try {
            if (contractRecord.contractNbr.isNullOrBlank()) {
                errorMessage.append(" # Contract Nbr field can't be left blank")
            }

            if (contractRecord.customerNbr.isNullOrBlank()) {
                errorMessage.append(" # Customer Nbr field can't be left blank")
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