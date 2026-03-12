package com.r3.ncr.api.service.import

import com.r3.ncr.api.dto.CustomerMapDto
import com.r3.ncr.api.dto.ImportExecutionResponse
import com.r3.ncr.api.dto.toDto
import com.r3.ncr.api.dto.truncate
import com.r3.ncr.api.enums.FileUploadStatus
import com.r3.ncr.api.extensions.formatMessage
import com.r3.ncr.api.model.AssetClassServiceMap
import com.r3.ncr.api.model.CustomerMapAuditLog
import com.r3.ncr.api.model.PIDMaster
import com.r3.ncr.api.model.ServiceType
import com.r3.ncr.api.repository.*
import com.r3.ncr.api.service.CustomerMapValidator
import com.r3.ncr.api.service.import.AssetClassServiceMapBulkImporter.AssetClassServiceMapHeader.*
import com.r3.ncr.api.service.support.AssetScanProcessingService
import com.r3.ncr.api.utils.CsvUtils
import org.apache.commons.csv.CSVFormat
import org.apache.commons.csv.CSVParser
import org.apache.commons.csv.CSVPrinter
import org.apache.commons.csv.CSVRecord
import org.slf4j.Logger
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Value
import org.springframework.stereotype.Component
import java.io.File
import java.math.BigDecimal
import java.time.Duration
import java.time.LocalDateTime


@Component
class AssetClassServiceMapBulkImporter(
    private val assetClassServiceMapRepository: AssetClassServiceMapRepository,
    private val assetRepository: AssetRepository,
    private val coverageRepository: ServiceCoverageRepository,
    private val serviceTypeRepository: ServiceTypeRepository,
    private val pidMasterRepository: PIDMasterRepository,
    private val auditLogRepository: CustomerMapAuditLogRepository,
    private val assetScanProcessingService: AssetScanProcessingService
) : BaseBulkImporter() {
    private val logger: Logger = LoggerFactory.getLogger(this::class.java)

    private enum class AssetClassServiceMapHeader {
        AssetClass, ProductId, ServiceID, ServiceDescription, AnnualRate, Coverage, CustomerNbr, QuoteNbr, Action
    }

    @Value("\${uploads-dir}")
    private val uploadDir = "uploads"

    private var coverageSet = mutableSetOf<String>()
    private var serviceSet = mutableMapOf<String, ServiceType>()
    private var pidSet = mutableMapOf<String, PIDMaster>()

    companion object {
        const val ACTION_RECORD_DELETION = "D"
    }

    override fun processImportFile(
        modifiedBy: String, importFile: File, summaryFile: File, fileId: String, isFullUpload: Boolean
    ): ImportExecutionResponse? {
        val recordCount = assetClassServiceMapRepository.count()

        if(recordCount == 0L){
            return processFreshImport(modifiedBy, importFile, summaryFile, fileId)
        }else{
            return processUpdateImport(modifiedBy, importFile, summaryFile, fileId, isFullUpload)
        }
    }

    private fun processFreshImport(
        modifiedBy: String, importFile: File, summaryFile: File, fileId: String
    ): ImportExecutionResponse?{
        var successCount = 0
        var failedCount = 0
        val startTimeStamp = LocalDateTime.now()

        validateImportFileLocation(uploadDir, importFile)

        serviceSet = serviceTypeRepository.findAll().associateBy({ it.serviceNbr!! }, { it }).toMutableMap()
        pidSet = pidMasterRepository.findAll().associateBy({ it.productId!! }, { it }).toMutableMap()
        coverageSet = coverageRepository.findAll().map { it.coverage }.toMutableSet()


        importFile.bufferedReader().use { inBufferedReader ->
            summaryFile.bufferedWriter().use { outBufferedWriter ->
                prepareSummaryHeader(inBufferedReader, outBufferedWriter, 1) //To Skip Source Headers & write

                CSVParser(
                    inBufferedReader,
                    CSVFormat.Builder.create().setHeader(AssetClassServiceMapHeader::class.java).build()
                ).use { csvParser ->
                    CSVPrinter(outBufferedWriter, CSVFormat.Builder.create().build()).use { csvPrinter ->

                        for (csvRecord in csvParser) {
                            // Terminate processing if data reset is requested
                            if(isResetRequested){
                                reset()
                                return null
                            }

                            var executionStatus = false
                            var executionSummary = "N/A"
                            try {
                                val assetClass = csvRecord.get(AssetClass)
                                val productId = csvRecord.get(ProductId)
                                val serviceID = csvRecord.get(ServiceID)
                                val annualRateString = CustomerMapValidator.formatAnnualRate(csvRecord.get(AnnualRate))
                                val coverage = csvRecord.get(Coverage)
                                val customerNbr = csvRecord.get(CustomerNbr)
                                val quoteNbr = csvRecord.get(QuoteNbr)


                                if (CustomerMapValidator.validate(
                                        csvRecord.toCustomerMapDto(modifiedBy),
                                        pidSet, serviceSet, coverageSet
                                    )) {
                                    val annualRate = annualRateString.toBigDecimal()
                                    var customerClassServiceRecord = findAssetClassServiceMap(customerNbr, assetClass, serviceSet[serviceID], productId)

                                    if (customerClassServiceRecord == null) {
                                        customerClassServiceRecord = AssetClassServiceMap(
                                            customerNbr = customerNbr,
                                            assetClass = assetClass,
                                            productId = productId,
                                            serviceId = serviceSet[serviceID],
                                            annualRate = annualRate,
                                            coverage = coverage,
                                            quoteNbr = quoteNbr,
                                            isProcessed = true,
                                            createdBy = modifiedBy,
                                            createdAt = LocalDateTime.now(),
                                            updatedAt = LocalDateTime.now(),
                                            updatedBy = modifiedBy
                                        )
                                        assetClassServiceMapRepository.save(customerClassServiceRecord)
                                        executionStatus = true
                                        executionSummary = "New Record Added, Timestamp: ${LocalDateTime.now()}"
                                        successCount++
                                    }else{
                                        failedCount++
                                        executionSummary = "Record failed: Duplicate Record"
                                        logger.info("Record failed: Cause: Duplicate Record")
                                    }
                                } else {
                                    failedCount++
                                }
                            } catch (e: Exception) {
                                failedCount++
                                executionSummary =
                                    "Warning: " + e.message + " # " + (e.cause?.let { it.toString() + (it.cause ?: "") }
                                        ?: "")
                                logger.info("Record failed: Cause: " + e.formatMessage())
                            }

                            auditLogRepository.save(toAuditLog(
                                fileId, modifiedBy, csvRecord,
                                if(executionStatus) 1 else 0,
                                executionSummary)
                            )

                            csvPrinter.printRecord(
                                *csvRecord.toList().map {
                                    if (it == csvRecord.get(AnnualRate)) CustomerMapValidator.formatAnnualRate(it) else it
                                    CsvUtils.escapeAndSanitizeCsvField(it)
                                }.toTypedArray(),
                                (if (executionStatus) "Success" else "Fail"),
                                CsvUtils.escapeAndSanitizeCsvField(executionSummary)
                            )
                        }
                    }
                }
            }
        }

        reset()
        return ImportExecutionResponse(
            FileUploadStatus.Completed,
            successCount,
            failedCount,
            startTimeStamp,
            Duration.between(startTimeStamp, LocalDateTime.now()).toMillis(),
            FileUploadStatus.Completed.name
        )
    }

    private fun reset(){
        coverageSet.clear()
        serviceSet.clear()
        pidSet.clear()
    }

    private fun processUpdateImport(
        modifiedBy: String, importFile: File, summaryFile: File, fileId: String, isFullUpload:Boolean
    ): ImportExecutionResponse?{
        var successCount = 0
        var failedCount = 0
        val startTimeStamp = LocalDateTime.now()
        val assetIdSet = mutableSetOf<String>()
        val deletedEntriesInFullRefresh = mutableSetOf<String>()

        validateImportFileLocation(uploadDir, importFile)

        assetClassServiceMapRepository.updateProcessedStatus(false)
        serviceSet = serviceTypeRepository.findAll().associateBy({ it.serviceNbr!! }, { it }).toMutableMap()
        pidSet = pidMasterRepository.findAll().associateBy({ it.productId!! }, { it }).toMutableMap()
        coverageSet = coverageRepository.findAll().map { it.coverage }.toMutableSet()

        importFile.bufferedReader().use { inBufferedReader ->
            summaryFile.bufferedWriter().use { outBufferedWriter ->
                prepareSummaryHeader(inBufferedReader, outBufferedWriter, 1) //To Skip Source Headers & write

                CSVParser(
                    inBufferedReader,
                    CSVFormat.Builder.create().setHeader(AssetClassServiceMapHeader::class.java).build()
                ).use { csvParser ->
                    CSVPrinter(outBufferedWriter, CSVFormat.Builder.create().build()).use { csvPrinter ->

                        for (csvRecord in csvParser) {
                            // Terminate processing if data reset is requested
                            if(isResetRequested){
                                reset()
                                return null
                            }

                            var executionStatus = 0
                            var executionSummary = "N/A"
                            var isNewRecord = false
                            var isMarkedDeletionAndRecordNotExists = false
                            var assetClassServiceMap : AssetClassServiceMap? = null
                            try {
                                val assetClass = csvRecord.get(AssetClass)
                                val productId = csvRecord.get(ProductId)
                                val serviceID = csvRecord.get(ServiceID)
                                val serviceDesc = csvRecord.get(ServiceDescription)
                                val annualRateString = CustomerMapValidator.formatAnnualRate(csvRecord.get(AnnualRate))
                                val coverage = csvRecord.get(Coverage)
                                val customerNbr = csvRecord.get(CustomerNbr)
                                val quoteNbr = csvRecord.get(QuoteNbr)
                                val indexMaxColumnHeader = 8
                                val action = if (indexMaxColumnHeader < csvRecord.size()) {
                                    csvRecord.get(Action)
                                } else {
                                    ""  // Assign empty string if index is out of bounds
                                }


                                //checking if current record exists in the database or not
                                assetClassServiceMap = findAssetClassServiceMap(customerNbr , assetClass, serviceSet[serviceID], productId)
                                if(assetClassServiceMap == null) {
                                    isNewRecord = true // setting flag to true for new record
                                }

                                if (CustomerMapValidator.validate(
                                        csvRecord.toCustomerMapDto(modifiedBy),
                                        pidSet, serviceSet, coverageSet
                                    )) {
                                    // Persist new Record
                                    val annualRate = annualRateString.toBigDecimal()
                                    if (assetClassServiceMap == null) {
                                        assetClassServiceMap = AssetClassServiceMap(
                                            customerNbr = customerNbr,
                                            assetClass = assetClass,
                                            productId = productId,
                                            serviceId = serviceSet[serviceID]!!,
                                            annualRate = annualRate,
                                            coverage = coverage,
                                            quoteNbr = quoteNbr,
                                            isProcessed = true,
                                            createdBy = modifiedBy,
                                            createdAt = LocalDateTime.now(),
                                            updatedAt = LocalDateTime.now(),
                                            updatedBy = modifiedBy
                                        )
                                        if(ACTION_RECORD_DELETION == action){
                                            executionSummary = "Row cannot be deleted since it does not exist in database, Timestamp: ${LocalDateTime.now()}"
                                            executionStatus = 0
                                            isMarkedDeletionAndRecordNotExists =true
                                            failedCount++
                                        }else{
                                            assetClassServiceMapRepository.save(assetClassServiceMap)
                                            assetIdSet.addAll(getAssetIdsToProcess(assetClassServiceMap))
                                            executionSummary = "New Record Added, Timestamp: ${LocalDateTime.now()}"
                                            executionStatus = 1
                                        }
                                    }else{
                                        //Delete (Soft-delete) CMAP record with action='D'
                                        if(ACTION_RECORD_DELETION == action){
                                            logger.info("Record marked for deletion..")
                                            if(assetClassServiceMap.isdeleted){
                                                executionSummary = "Row cannot be deleted since it does not exist in database, Timestamp: ${LocalDateTime.now()}"
                                                executionStatus = 0
                                                isMarkedDeletionAndRecordNotExists =true
                                                failedCount++
                                            }else {
                                                assetClassServiceMapRepository.save(
                                                    assetClassServiceMap.copy(
                                                        isdeleted = true,
                                                        isactive = false,
                                                        isProcessed = true,
                                                        updatedAt = LocalDateTime.now(),
                                                        updatedBy = modifiedBy
                                                    )
                                                )
                                                assetIdSet.addAll(getAssetIdsToProcess(assetClassServiceMap))
                                                executionSummary = "Record Deleted, Timestamp: ${LocalDateTime.now()}"
                                                executionStatus = 1
                                            }
                                        }
                                        else if (assetClassServiceMap.isdeleted){
                                                logger.info("Existing soft-deleted record..")
                                                assetClassServiceMapRepository.save(
                                                assetClassServiceMap.copy(
                                                    annualRate = annualRate,
                                                    coverage = coverage,
                                                    quoteNbr = quoteNbr,
                                                    isdeleted = false,
                                                    isactive = true,
                                                    isProcessed = true,
                                                    updatedAt = LocalDateTime.now(),
                                                    updatedBy = modifiedBy
                                                )
                                            )
                                            assetIdSet.addAll(getAssetIdsToProcess(assetClassServiceMap))
                                            executionSummary = "New Record Added, Timestamp: ${LocalDateTime.now()}"
                                            executionStatus = 1

                                        }

                                        // Skip Duplicate Records
                                        else if(isDuplicate(assetClassServiceMap, serviceDesc,annualRate,coverage,quoteNbr)){
                                            executionSummary = "Duplicate Record, Timestamp: ${LocalDateTime.now()}"
                                            executionStatus = 2
                                            assetClassServiceMapRepository.save(
                                                assetClassServiceMap.copy(
                                                   isProcessed = true
                                                )
                                            )
                                        }
                                        // Update Existing Record
                                        else{
                                            val changes = getChanges(assetClassServiceMap,annualRate,coverage,quoteNbr)
                                            assetClassServiceMapRepository.save(
                                                assetClassServiceMap.copy(
                                                    annualRate = annualRate,
                                                    coverage = coverage,
                                                    quoteNbr = quoteNbr,
                                                    isProcessed = true,
                                                    updatedAt = LocalDateTime.now(),
                                                    updatedBy = modifiedBy
                                                )
                                            )
                                            assetIdSet.addAll(getAssetIdsToProcess(assetClassServiceMap))

                                            executionSummary = "Record Updated, $changes Timestamp: ${LocalDateTime.now()}"
                                            executionStatus = 1
                                        }
                                    }
                                    if(!isMarkedDeletionAndRecordNotExists)
                                     successCount++
                                } else {
                                    failedCount++
                                }
                                } catch (e: Exception) {
                                    executionSummary =
                                    "Warning: " + e.message + " # " + (e.cause?.let { it.toString() + (it.cause ?: "") }
                                        ?: "")
                                    // setting executionStatus SKIPPED and isProcessed TRUE for duplicate records with wrong coverage code
                                    if(!isNewRecord && assetClassServiceMap!=null){
                                        if(!CustomerMapValidator.isValidCoverageCode(csvRecord.get(Coverage), coverageSet)){
                                            if(isFullUpload) {
                                                successCount++;
                                                executionStatus = 2
                                            }else{
                                                failedCount++;
                                                executionStatus = 0
                                            }

                                            assetClassServiceMapRepository.save(
                                                assetClassServiceMap.copy(
                                                    isProcessed = true
                                                )
                                            )
                                        }else{
                                            failedCount++
                                            executionSummary =
                                                if(isFullUpload) {
                                                    "Warning: Record Deleted, " +
                                                    e.message + " # " + (e.cause?.let { it.toString() + (it.cause ?: "") } ?: "")
                                                }
                                                else {
                                                    "Warning: " +
                                                    e.message + " # " + (e.cause?.let { it.toString() + (it.cause ?: "") } ?: "")
                                                }
                                            if(assetClassServiceMap.id!=null) deletedEntriesInFullRefresh.add(assetClassServiceMap.id!!)
                                        }
                                    }else{
                                        failedCount++;
                                        if( assetClassServiceMap!= null) {
                                            if(assetClassServiceMap.id!=null) deletedEntriesInFullRefresh.add(assetClassServiceMap.id!!)
                                        }
                                    }


                                    logger.info("Record failed: Cause: " + e.formatMessage())
                                }

                            auditLogRepository.save(toAuditLog(
                                fileId, modifiedBy, csvRecord,
                                executionStatus,
                                executionSummary)
                            )

                            csvPrinter.printRecord(
                                *csvRecord.toList().map {
                                    if (it == csvRecord.get(AnnualRate)) CustomerMapValidator.formatAnnualRate(it) else it
                                    CsvUtils.escapeAndSanitizeCsvField(it)
                                }.toTypedArray(),
                                (when(executionStatus){
                                    0 -> "Fail"
                                    1 -> "Success"
                                    2 -> "Skipped"
                                    else -> ""
                                }),
                                CsvUtils.escapeAndSanitizeCsvField(executionSummary)
                            )
                        }
                    }
                }
            }
        }

        processAssetClassService(isFullUpload, modifiedBy, assetIdSet, deletedEntriesInFullRefresh, fileId)
        logger.info("isFullUpload :$isFullUpload, assetIdSet :$assetIdSet")

        // Update assets for auto rule processing
        if(assetIdSet.isNotEmpty()) {
            //assetRepository.markScanProcessRequire(assetIdSet.toList())
            assetScanProcessingService.markAssetsForScanProcessing(assetIdSet)
        }

        coverageSet.clear()
        serviceSet.clear()
        pidSet.clear()
        return ImportExecutionResponse(
            FileUploadStatus.Completed,
            successCount,
            failedCount,
            startTimeStamp,
            Duration.between(startTimeStamp, LocalDateTime.now()).toMillis(),
            FileUploadStatus.Completed.name
        )
    }

    private fun toAuditLog(
        fileId: String,
        uploadedBy: String,
        csvRecord: CSVRecord,
        executionStatus: Int,
        executionSummary: String
    ): CustomerMapAuditLog {
        val serviceDesc = serviceTypeRepository.findByServiceNbr(csvRecord.get(ServiceID))?.serviceDescription
        var summary = executionSummary.split("Timestamp:")[0]
        if(summary.lastIndexOf(",")>0){
            summary = summary.substring(0, summary.lastIndexOf(","))
        }

        return CustomerMapAuditLog(
            fileId = fileId,
            customerNbr = csvRecord.get(CustomerNbr),
            assetClass = csvRecord.get(AssetClass),
            productId = csvRecord.get(ProductId),
            serviceNbr = csvRecord.get(ServiceID),
            serviceDescription = serviceDesc,
            annualRate = csvRecord.get(AnnualRate),
            coverage = csvRecord.get(Coverage),
            quoteNbr = csvRecord.get(QuoteNbr),
            uploadedBy = uploadedBy,
            executionStatus = when(executionStatus){
                0 -> "Fail"
                1 -> "Success"
                2 -> "Skipped"
                else -> ""
            },
            executionSummary = summary
        ).truncate()
    }

    private fun toAuditLog(
        fileId: String,
        uploadedBy: String,
        serviceMap: AssetClassServiceMap,
        executionStatus: Int,
        executionSummary: String
    ): CustomerMapAuditLog {
        var summary = executionSummary.split("Timestamp:")[0]
        if(summary.lastIndexOf(",")>0){
            summary = summary.substring(0, summary.lastIndexOf(","))
        }

        return CustomerMapAuditLog(
            fileId = fileId,
            customerNbr = serviceMap.customerNbr,
            assetClass = serviceMap.assetClass,
            productId = serviceMap.productId,
            serviceNbr = serviceMap.serviceId?.serviceNbr,
            serviceDescription = serviceMap.serviceId?.serviceDescription,
            annualRate = serviceMap.annualRate?.toPlainString(),
            coverage = serviceMap.coverage,
            quoteNbr = serviceMap.quoteNbr,
            uploadedBy = uploadedBy,
            executionStatus = when (executionStatus) {
                0 -> "Fail"
                1 -> "Success"
                2 -> "Skipped"
                else -> ""
            },
            executionSummary = summary
        ).truncate()
    }


    private fun findAssetClassServiceMap(
        customerNbr: String, assetClass: String, serviceID: ServiceType?, productId: String): AssetClassServiceMap? {
        return assetClassServiceMapRepository.findByCustomerNbrAndAssetClassAndServiceIdAndProductId(
            customerNbr, assetClass, serviceID, productId
        )
    }

    private fun getAssetIdsToProcess(customerClassService: AssetClassServiceMap): List<String> {
        return assetRepository.findAssetIdByCustomerAndAssetClass(
            customerClassService.customerNbr,
            customerClassService.assetClass
        )
    }

    private fun getChanges(
        assetClassServiceMap: AssetClassServiceMap,
        annualRate: BigDecimal,
        coverage: String,
        quoteNbr: String
    ): String {
        var changes = "FIELDS CHANGED: "
        if(!assetClassServiceMap.annualRate!!.equals(annualRate)){
            changes += "Annual Rate: ${assetClassServiceMap.annualRate} --> $annualRate, "
        }
        if(!assetClassServiceMap.coverage.equals(coverage)){
            changes += "Coverage: ${assetClassServiceMap.coverage} --> $coverage, "
        }
        if(!assetClassServiceMap.quoteNbr.equals(quoteNbr)){
            changes += "Quote Number: ${assetClassServiceMap.quoteNbr} --> $quoteNbr, "
        }
        return changes
    }

    private fun isDuplicate(
        assetClassServiceMap: AssetClassServiceMap,
        serviceDesc: String,
        annualRate: BigDecimal,
        coverage: String,
        quoteNbr: String
    ): Boolean{
        if( assetClassServiceMap.annualRate!!.equals(annualRate)
            && assetClassServiceMap.coverage.equals(coverage)
            && assetClassServiceMap.quoteNbr.equals(quoteNbr)
        ){
            return true
        }
        return false
    }

    /**
     * Func to handle soft-deletion in case of CMAP Full Upload
     *
     * @param isFullUpload
     * @param modifiedBy
     * @param assetIdSet
     */
    private fun processAssetClassService(isFullUpload: Boolean, modifiedBy: String, assetIdSet: MutableSet<String>, deletedEntriesInFullRefresh: MutableSet<String>, fileId: String) {
        if (isFullUpload) {
            // Fetch assets that need processing
            val customerClassServiceToDelete = assetClassServiceMapRepository.findByIsProcessed(false)

            // Proceed only if there are entities to update
            if (customerClassServiceToDelete.isNotEmpty()) {
                val currentTime = LocalDateTime.now()

                //Filter isDeleted=false since for already deleted record automation rule no need to run
                customerClassServiceToDelete.filter {!it.isdeleted}.forEach { serviceMap ->
                    // Add asset IDs to the set
                    assetIdSet.addAll(getAssetIdsToProcess(serviceMap))

                    // Update entity properties and save
                    updateAndSaveAssetClassService(serviceMap, currentTime, modifiedBy)

                    //Save to Audit Log

                    if(!deletedEntriesInFullRefresh.contains(serviceMap.id)) {
                        auditLogRepository.save(
                            toAuditLog(
                                fileId, modifiedBy, serviceMap,
                                1,
                                "Deleted as part of full refresh, Timestamp: ${LocalDateTime.now()}"
                            )
                        )
                    }
                }

                // Optionally handle auditing (e.g., uncomment to include hard delete logic)
                // assetClassServiceMapRepository.deleteUnprocessed()
            }
        }
    }

    private fun updateAndSaveAssetClassService(
        serviceMap: AssetClassServiceMap,
        updatedAt: LocalDateTime,
        modifiedBy: String
    ) {
        // Update entity and save with new properties
        assetClassServiceMapRepository.save(serviceMap.copy(
            isdeleted = true,
            isactive = false,
            isProcessed = true,
            updatedAt = updatedAt,
            updatedBy = modifiedBy
        ))
    }

    private fun CSVRecord.toCustomerMapDto(
        createdBy: String,
    ) = CustomerMapDto(
        customerNbr = get(CustomerNbr),
        assetClass = get(AssetClass),
        productId = get(ProductId),
        serviceId = ServiceType(serviceNbr = get(ServiceID)).toDto(),
        annualRate = CustomerMapValidator.formatAnnualRate(get(AnnualRate)),
        coverage = get(Coverage),
        quoteNbr = get(QuoteNbr),
        createdBy = createdBy,
        updatedBy = createdBy,
        createdAt = LocalDateTime.now(),
        updatedAt = LocalDateTime.now(),
        isactive = true,
        isdeleted = false
    )

}