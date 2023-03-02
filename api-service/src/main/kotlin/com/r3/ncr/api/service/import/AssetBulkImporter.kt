package com.r3.ncr.api.service.import

import com.r3.ncr.api.dto.ImportExecutionResponse
import com.r3.ncr.api.model.Asset
import com.r3.ncr.api.model.Contract
import com.r3.ncr.api.model.Customer
import com.r3.ncr.api.model.enum.AssetStatus
import com.r3.ncr.api.model.enum.AssetType
import com.r3.ncr.api.repository.AssetRepository
import com.r3.ncr.api.repository.ContractRepository
import com.r3.ncr.api.repository.CustomerRepository
import com.r3.ncr.api.utils.ImpexUtil
import org.apache.commons.csv.CSVFormat
import org.apache.commons.csv.CSVParser
import org.springframework.stereotype.Component
import java.io.InputStream
import java.time.Duration
import java.time.LocalDateTime
import java.util.*


@Component
class AssetBulkImporter(private val assetRepository: AssetRepository, private val customerRepository: CustomerRepository, private val contractRepository: ContractRepository) : BaseBulkImporter() {
    override fun processImportFile(modifiedBy: String, inputStream: InputStream): ImportExecutionResponse {
        val bufferedReader = inputStream.bufferedReader()
        val csvParser = CSVParser(bufferedReader, CSVFormat.DEFAULT, 0, 4)
        var newCount: Int = 0
        var updateCount: Int = 0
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
                val addressLine1 = csvRecord.get(7)
                val addressLine2 = csvRecord.get(8)
                val city = csvRecord.get(9)
                val state = csvRecord.get(10)
                val province = csvRecord.get(11)
                val postalCode = csvRecord.get(12)
                val country = csvRecord.get(13)
                val geoTag = csvRecord.get(14)
                val isRetired = csvRecord.get(15)
                val customerNo = csvRecord.get(16)
                val contractNo = csvRecord.get(17)
                val status = csvRecord.get(18)
                val atDestination = csvRecord.get(19)

                val optionalContract = contractRepository.findByContractNbr(contractNo)
                var customer: Customer? = null
                var contract: Contract? = null

                if (optionalContract.isPresent) {
                    contract = optionalContract.get()
                    customer = contract.customer
                }

                if(customer == null){
                    val optCustomer = customerRepository.findByCustomerNbr(customerNo)
                    customer = optCustomer.get()
                }

                val optionalAsset = assetRepository.findBySerialNbr(serialNbr)
                if (optionalAsset.isPresent) {
                    val asset = optionalAsset.get()
                    assetRepository.save(
                        asset.copy(
                            assetType = assetType,
                            itemInstance = itemInstance,
                            manufacturer = manufacturer,
                            productId = productId,
                            serialNbr = serialNbr,
                            softwareKeyId = softwareKeyId,
                            owner = owner,
                            addressLine1 = addressLine1,
                            addressLine2 = addressLine2,
                            city = city,
                            state = state,
                            province = province,
                            postalCode = postalCode,
                            country = country,
                            geotag = geoTag,
                            isretired = ImpexUtil.toBooleanVal(isRetired),
                            status = AssetStatus.valueOf(status),
                            atDestination = ImpexUtil.toBooleanVal(atDestination),
                            createdBy = modifiedBy,
                            updatedBy = modifiedBy,
                            updatedAt = LocalDateTime.now(),
                            //isactive = active,
                            //isdeleted = false,
                            customer = customer,
                            contract = contract
                        )
                    )
                    updateCount++
                } else {
                    val uuid = UUID.randomUUID().toString()
                    val asset = Asset(
                        id = uuid,
                        assetType = assetType,
                        itemInstance = itemInstance,
                        manufacturer = manufacturer,
                        productId = productId,
                        serialNbr = serialNbr,
                        softwareKeyId = softwareKeyId,
                        owner = owner,
                        addressLine1 = addressLine1,
                        addressLine2 = addressLine2,
                        city = city,
                        state = state,
                        province = province,
                        postalCode = postalCode,
                        country = country,
                        geotag = geoTag,
                        isretired = ImpexUtil.toBooleanVal(isRetired),
                        status = AssetStatus.valueOf(status),
                        atDestination = ImpexUtil.toBooleanVal(atDestination),
                        createdBy = modifiedBy,
                        updatedBy = modifiedBy,
                        createdAt = LocalDateTime.now(),
                        updatedAt = LocalDateTime.now(),
                        isactive = true,
                        isdeleted = false,
                        customer = customer,
                        contract = contract
                    )
                    customerRepository.save(customer)
                    newCount++
                }
            } catch (e: Exception) {
                failedCount++
            }
        }

        return ImportExecutionResponse(
            newCount,
            updateCount,
            failedCount,
            startTimeStamp,
            Duration.between(startTimeStamp, LocalDateTime.now()).toMillis(),
            ""
        )
    }

}