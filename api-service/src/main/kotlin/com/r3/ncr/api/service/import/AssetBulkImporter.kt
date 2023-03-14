package com.r3.ncr.api.service.import

import com.r3.ncr.api.dto.ImportExecutionResponse
import com.r3.ncr.api.exception.RecordValidationFailedException
import com.r3.ncr.api.model.Asset
import com.r3.ncr.api.model.Contract
import com.r3.ncr.api.model.Customer
import com.r3.ncr.api.model.Site
import com.r3.ncr.api.model.enum.AssetStatus
import com.r3.ncr.api.model.enum.AssetType
import com.r3.ncr.api.repository.AssetRepository
import com.r3.ncr.api.repository.ContractRepository
import com.r3.ncr.api.repository.CustomerRepository
import com.r3.ncr.api.repository.SiteRepository
import com.r3.ncr.api.service.import.data.AssetRecord
import com.r3.ncr.api.service.import.data.CustomerRecord
import com.r3.ncr.api.service.import.data.toModel
import com.r3.ncr.api.service.import.data.toUpdatedModel
import com.r3.ncr.api.utils.ImpexUtil
import org.apache.commons.csv.CSVFormat
import org.apache.commons.csv.CSVParser
import org.springframework.stereotype.Component
import java.io.File
import java.io.FileInputStream
import java.time.Duration
import java.time.LocalDateTime
import java.util.*


@Component
class AssetBulkImporter(private val assetRepository: AssetRepository, private val customerRepository: CustomerRepository, private val contractRepository: ContractRepository, private val siteRepository: SiteRepository) : BaseBulkImporter() {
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
                val assetType = AssetType.valueOf(csvRecord.get(0))
                val itemInstance = csvRecord.get(1)
                val manufacturer = csvRecord.get(2)
                val productId = csvRecord.get(3)
                val serialNbr = csvRecord.get(4)
                val softwareKeyId = csvRecord.get(5)
                val owner = csvRecord.get(6)
                val geoTag = csvRecord.get(7)
                val isRetired = ImpexUtil.toBooleanVal(csvRecord.get(8))
                val customerNo = csvRecord.get(9)
                val ncrSiteID = csvRecord.get(10)
                val contractNo = csvRecord.get(11)
                val status = AssetStatus.valueOf(csvRecord.get(12))
                val atDestination = ImpexUtil.toBooleanVal(csvRecord.get(13))
                val services = ImpexUtil.splitToArray(csvRecord.get(14))

                val assetRecord = AssetRecord(assetType, itemInstance, manufacturer, productId,serialNbr, softwareKeyId,owner, isRetired, atDestination, customerNo, ncrSiteID, contractNo, services)

                if(validateRecord(assetRecord)){
                    val optionalContract = contractRepository.findByContractNbr(contractNo)
                    var customer: Customer? = null
                    var contract: Contract? = null
                    var site: Site? = null

                    if (optionalContract.isPresent) {
                        contract = optionalContract.get()
                        customer = contract.customer
                    }

                    if(customer == null && customerNo.isNotEmpty()){
                        val optCustomer = customerRepository.findByCustomerNbr(customerNo)
                        customer = optCustomer.get()
                    }

                    if(ncrSiteID.isNotEmpty()){
                        val optionalSite = siteRepository.findByNcrSiteId(ncrSiteID)
                        site = optionalSite.get()
                    }

                    val optionalAsset = assetRepository.findBySerialNbr(serialNbr)
                    if (optionalAsset.isPresent) {
                        assetRepository.save(optionalAsset.get().toUpdatedModel(modifiedBy, AssetStatus.Initialized, assetRecord, customer, site, contract))
                    } else {
                        assetRepository.save(assetRecord.toModel(UUID.randomUUID().toString(), modifiedBy, AssetStatus.Initialized, customer, site, contract))
                    }
                    successCount++
                }
            } catch (e: Exception) {
                failedCount++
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