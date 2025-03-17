package com.r3.ncr.api.service.import

import com.r3.ncr.api.dto.ImportExecutionResponse
import com.r3.ncr.api.dto.truncate
import com.r3.ncr.api.enums.FileUploadStatus
import com.r3.ncr.api.exception.RecordValidationFailedException
import com.r3.ncr.api.extensions.StringValidity
import com.r3.ncr.api.extensions.formatMessage
import com.r3.ncr.api.extensions.validate
import com.r3.ncr.api.model.AssetClassServiceMap
import com.r3.ncr.api.model.CustomerMapAuditLog
import com.r3.ncr.api.model.PIDMaster
import com.r3.ncr.api.model.ServiceType
import com.r3.ncr.api.repository.*
import com.r3.ncr.api.service.import.AssetClassServiceMapBulkImporter.AssetClassServiceMapHeader.*
import com.r3.ncr.api.service.import.ImportFieldValidation.*
import org.apache.commons.csv.CSVFormat
import org.apache.commons.csv.CSVParser
import org.apache.commons.csv.CSVPrinter
import org.apache.commons.csv.CSVRecord
import org.slf4j.Logger
import org.slf4j.LoggerFactory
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
    private val auditLogRepository: CustomerMapAuditLogRepository
) : BaseBulkImporter() {
    private val logger: Logger = LoggerFactory.getLogger(this::class.java)

    private enum class AssetClassServiceMapHeader {
        AssetClass, ProductId, ServiceID, ServiceDescription, AnnualRate, Coverage, CustomerNbr, QuoteNbr, Action
    }

    private var coverageSet = mutableSetOf<String>()
    private var serviceSet = mutableMapOf<String, ServiceType>()
    private var pidSet = mutableMapOf<String, PIDMaster>()

    private var isValidCoverageCode = false
    companion object {
        const val ACTION_RECORD_DELETION = "D"
    }

    override fun processImportFile(
        modifiedBy: String, importFile: File, summaryFile: File, fileId: String, isFullUpload: Boolean
    ): ImportExecutionResponse {
        val recordCount = assetClassServiceMapRepository.count()

        if(recordCount == 0L){
            return processFreshImport(modifiedBy, importFile, summaryFile, fileId)
        }else{
            return processUpdateImport(modifiedBy, importFile, summaryFile, fileId, isFullUpload)
        }
    }

    private fun processFreshImport(
        modifiedBy: String, importFile: File, summaryFile: File, fileId: String
    ): ImportExecutionResponse{
        var successCount = 0
        var failedCount = 0
        val startTimeStamp = LocalDateTime.now()

        serviceSet = serviceTypeRepository.findAll().associateBy({ it.serviceNbr!! }, { it }).toMutableMap()
        pidSet = pidMasterRepository.findAll().associateBy({ it.productId!! }, { it }).toMutableMap()

        importFile.bufferedReader().use { inBufferedReader ->
            summaryFile.bufferedWriter().use { outBufferedWriter ->
                prepareSummaryHeader(inBufferedReader, outBufferedWriter, 1) //To Skip Source Headers & write

                CSVParser(
                    inBufferedReader,
                    CSVFormat.Builder.create().setHeader(AssetClassServiceMapHeader::class.java).build()
                ).use { csvParser ->
                    CSVPrinter(outBufferedWriter, CSVFormat.Builder.create().build()).use { csvPrinter ->

                        for (csvRecord in csvParser) {
                            var executionStatus = false
                            var executionSummary = "N/A"
                            try {
                                val assetClass = csvRecord.get(AssetClass)
                                val productId = csvRecord.get(ProductId)
                                val serviceID = csvRecord.get(ServiceID)
                                val serviceDesc = csvRecord.get(ServiceDescription)
                                val annualRateString = formatAnnualRate(csvRecord.get(AnnualRate))
                                val coverage = csvRecord.get(Coverage)
                                val customerNbr = csvRecord.get(CustomerNbr)
                                val quoteNbr = csvRecord.get(QuoteNbr)


                                if (validateRecord(csvRecord)) {
                                    val annualRate = annualRateString.toBigDecimal()
                                    var customerClassServiceRecord = findAssetClassServiceMap(customerNbr, assetClass, serviceSet[serviceID], productId)

                                    if (customerClassServiceRecord == null) {
                                        customerClassServiceRecord = AssetClassServiceMap(
                                            customerNbr = customerNbr,
                                            assetClass = assetClass,
                                            productId = productId,
                                            serviceId = serviceSet[serviceID],
                                            serviceDescription = serviceDesc,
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
                                    if (it == csvRecord.get(AnnualRate)) formatAnnualRate(it) else it
                                }.toTypedArray(),
                                (if (executionStatus) "Success" else "Fail"),
                                executionSummary
                            )
                        }
                    }
                }
            }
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

    private fun processUpdateImport(
        modifiedBy: String, importFile: File, summaryFile: File, fileId: String, isFullUpload:Boolean
    ): ImportExecutionResponse{
        var successCount = 0
        var failedCount = 0
        val startTimeStamp = LocalDateTime.now()
        val assetIdSet = mutableSetOf<String>()
        val deletedEntriesInFullRefresh = mutableSetOf<String>()

        assetClassServiceMapRepository.updateProcessedStatus(false)
        serviceSet = serviceTypeRepository.findAll().associateBy({ it.serviceNbr!! }, { it }).toMutableMap()
        pidSet = pidMasterRepository.findAll().associateBy({ it.productId!! }, { it }).toMutableMap()

        importFile.bufferedReader().use { inBufferedReader ->
            summaryFile.bufferedWriter().use { outBufferedWriter ->
                prepareSummaryHeader(inBufferedReader, outBufferedWriter, 1) //To Skip Source Headers & write

                CSVParser(
                    inBufferedReader,
                    CSVFormat.Builder.create().setHeader(AssetClassServiceMapHeader::class.java).build()
                ).use { csvParser ->
                    CSVPrinter(outBufferedWriter, CSVFormat.Builder.create().build()).use { csvPrinter ->

                        for (csvRecord in csvParser) {
                            var executionStatus = 0
                            var executionSummary = "N/A"
                            var isNewRecord = false
                            var isMarkedDeletionAndRecordNotExists = false
                            isValidCoverageCode = false
                            var assetClassServiceMap : AssetClassServiceMap? = null
                            try {
                                val assetClass = csvRecord.get(AssetClass)
                                val productId = csvRecord.get(ProductId)
                                val serviceID = csvRecord.get(ServiceID)
                                val serviceDesc = csvRecord.get(ServiceDescription)
                                val annualRateString = formatAnnualRate(csvRecord.get(AnnualRate))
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

                                if (validateRecord(csvRecord)) {
                                    // Persist new Record
                                    val annualRate = annualRateString.toBigDecimal()
                                    if (assetClassServiceMap == null) {
                                        assetClassServiceMap = AssetClassServiceMap(
                                            customerNbr = customerNbr,
                                            assetClass = assetClass,
                                            productId = productId,
                                            serviceId = serviceSet[serviceID]!!,
                                            serviceDescription = serviceDesc,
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
                                                    serviceDescription = serviceDesc,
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
                                            val changes = getChanges(assetClassServiceMap, serviceDesc,annualRate,coverage,quoteNbr)
                                            assetClassServiceMapRepository.save(
                                                assetClassServiceMap.copy(
                                                    serviceDescription = serviceDesc,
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
                                    // setting executionStatus SKIPPED and isProcessed TRUE for duplicate records with wrong coverage code
                                    if(!isNewRecord && assetClassServiceMap!=null){
                                        if(!isValidCoverageCode){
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
                                        executionSummary =
                                            "Warning: " + e.message + " # " + (e.cause?.let { it.toString() + (it.cause ?: "") }
                                                ?: "")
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
                                    if (it == csvRecord.get(AnnualRate)) formatAnnualRate(it) else it
                                }.toTypedArray(),
                                (when(executionStatus){
                                    0 -> "Fail"
                                    1 -> "Success"
                                    2 -> "Skipped"
                                    else -> ""
                                }),
                                executionSummary
                            )
                        }
                    }
                }
            }
        }

        // Records to be deleted
      /*  val customerClassServiceToDelete = assetClassServiceMapRepository.findByIsProcessed(false)
        if(customerClassServiceToDelete.isNotEmpty()){
            customerClassServiceToDelete.map {
                assetIdSet.addAll(getAssetIdsToProcess(it))
            }
            assetClassServiceMapRepository.deleteUnprocessed()
        }*/
        processAssetClassService(isFullUpload, modifiedBy, assetIdSet, deletedEntriesInFullRefresh, fileId)
        logger.info("isFullUpload :$isFullUpload, assetIdSet :$assetIdSet")

        // Update assets for auto rule processing
        if(assetIdSet.isNotEmpty()) {
            assetRepository.markScanProcessRequire(assetIdSet.toList())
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
        return CustomerMapAuditLog(
            fileId = fileId,
            customerNbr = csvRecord.get(CustomerNbr),
            assetClass = csvRecord.get(AssetClass),
            productId = csvRecord.get(ProductId),
            serviceNbr = csvRecord.get(ServiceID),
            serviceDescription = csvRecord.get(ServiceDescription),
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
            executionSummary = executionSummary
        ).truncate()
    }

    private fun toAuditLog(
        fileId: String,
        uploadedBy: String,
        serviceMap: AssetClassServiceMap,
        executionStatus: Int,
        executionSummary: String
    ) = CustomerMapAuditLog(
        fileId = fileId,
        customerNbr = serviceMap.customerNbr,
        assetClass = serviceMap.assetClass,
        productId = serviceMap.productId,
        serviceNbr = serviceMap.serviceId?.serviceNbr,
        serviceDescription = serviceMap.serviceDescription,
        annualRate = serviceMap.annualRate.toString(),
        coverage = serviceMap.coverage,
        quoteNbr = serviceMap.quoteNbr,
        uploadedBy = uploadedBy,
        executionStatus = when(executionStatus){
            0 -> "Fail"
            1 -> "Success"
            2 -> "Skipped"
            else -> ""
        },
        executionSummary = executionSummary
    ).truncate()

    private fun formatAnnualRate(value: String): String {
        return value.replace(",", "")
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
        serviceDesc: String,
        annualRate: BigDecimal,
        coverage: String,
        quoteNbr: String
    ): String {
        var changes = "FIELDS CHANGED: "
        if(!assetClassServiceMap.serviceDescription.equals(serviceDesc)){
            changes += "Service Description: ${assetClassServiceMap.serviceDescription} --> $serviceDesc, "
        }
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
        if(assetClassServiceMap.serviceDescription.equals(serviceDesc)
            && assetClassServiceMap.annualRate!!.equals(annualRate)
            && assetClassServiceMap.coverage.equals(coverage)
            && assetClassServiceMap.quoteNbr.equals(quoteNbr)
        ){
            return true
        }
        return false
    }

    private fun validateRecord(csvRecord: CSVRecord): Boolean {
        val errorMessage = StringBuilder()
        try {
            errorMessage.append(listOf(
                csvRecord.get(AssetClass).validate(
                    fieldName = "Class", mandatory = true, maxLen = 4
                ), csvRecord.get(AnnualRate).validate(
                    fieldName = "Annual Rate", mandatory = true
                ),validateAnnualRate(csvRecord)
                , csvRecord.get(ProductId).validate(
                    fieldName = "Product Id",
                    maxLen = ProductIdValidation.maxLength,
                    minLen = ProductIdValidation.minLength
                ), validateProductID(csvRecord),
                csvRecord.get(ServiceID).validate(
                    fieldName = "ServiceID",
                    mandatory = true,
                    maxLen = ServiceNbrValidation.maxLength,
                    minLen = ServiceNbrValidation.minLength
                ), validateServiceID(csvRecord),
                csvRecord.get(ServiceDescription).validate(
                    fieldName = "ServiceDescription", mandatory = true, maxLen = 132
                ), csvRecord.get(CustomerNbr).validate(
                    fieldName = "Customer Nbr",
                    mandatory = true,
                    maxLen = CustomerNbrValidation.maxLength,
                    minLen = CustomerNbrValidation.minLength,
                    rules = CustomerNbrValidation.rules
                ), csvRecord.get(Coverage).validate(
                    fieldName = "Coverage", mandatory = false, maxLen = 15
                ), validateCoverage(csvRecord)
                 ,csvRecord.get(QuoteNbr).validate(
                    fieldName = "Quote Number", mandatory = true , maxLen = 16
                ),validateQuoteNumber(csvRecord)
            ).filter { it.message.isNotEmpty() }.joinToString { it.message })
        } catch (e: Exception) {
            throw RecordValidationFailedException(" # Record validation failed. " + errorMessage + e.formatMessage())
        }
        if (errorMessage.isNotBlank()) {
            throw RecordValidationFailedException(errorMessage.toString())
        }
        return true
    }

    private fun validateQuoteNumber(csvRecord: CSVRecord): StringValidity {
        val quoteNbr = csvRecord.get(QuoteNbr)
        if(quoteNbr.isNullOrBlank()) {
            return StringValidity(false, "")
        }
        val quoteNumberPattern = Regex("^\\d+-\\d+$")
        return if(quoteNbr.matches(quoteNumberPattern)) {
            StringValidity(true, "")
        }else{
            StringValidity(false ," # Quote Number is not in the correct format.")
        }
    }

    private fun validateAnnualRate(csvRecord: CSVRecord): StringValidity {
        return try {
            val annualRate = formatAnnualRate(csvRecord.get(AnnualRate))
            if(annualRate.isNullOrBlank()) {
                return StringValidity(false, "")
            }
            // Checking if the number contains a decimal point
            val hasDecimalPoint = annualRate.contains(".")

            // For numbers with decimal point, setting maxLen to 41 chars (40 digits + 1 decimal point)
            // For numbers without decimal point, setting it to only 40 chars
            val maxLength = if (hasDecimalPoint) 41 else 40

            if (annualRate.length > maxLength) {
                return StringValidity(false, " # Annual Rate cannot exceed 40 characters in total length.")
            }
            val rate = annualRate.toBigDecimal()
            //checking if annualRate value is a positive number with at most 29 decimal places
            if (rate < BigDecimal.ZERO) {
                StringValidity(false, " # Annual Rate value cannot be negative ")
            } else if(rate.scale() > 29) {
                StringValidity(false, " # Annual Rate cannot have more than 29 decimal places.")
            } else {
                StringValidity(true, "")
            }
        }catch (e: Exception) {
            StringValidity(false, " # Annual Rate must be a valid number.")
        }
    }

    private fun validateServiceID(csvRecord: CSVRecord): StringValidity {
        val serviceId = csvRecord.get(ServiceID)
        if(serviceSet.contains(serviceId)){
            return StringValidity(true,"")
        }else{
            return StringValidity(false," # Service ID $serviceId not found.")
        }
    }

    private fun validateProductID(csvRecord: CSVRecord): StringValidity {
        val productId = csvRecord.get(ProductId)

        if(productId.trim().isBlank() || pidSet.contains(productId)){
            return StringValidity(true,"")
        }else{
            return StringValidity(false," # ProductId ID $productId not found.")
        }
    }

    private fun validateCoverage(csvRecord: CSVRecord): StringValidity {
        if(coverageSet.isEmpty()){
            coverageSet = coverageRepository.findAll().map { it.coverage }.toMutableSet()
        }
        val coverage = csvRecord.get(Coverage)
        if(coverageSet.contains(coverage)){
            isValidCoverageCode = true
            return StringValidity(true,"")
        }else{
            return StringValidity(false," # Coverage $coverage not found in Coverage Map.")
        }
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

}