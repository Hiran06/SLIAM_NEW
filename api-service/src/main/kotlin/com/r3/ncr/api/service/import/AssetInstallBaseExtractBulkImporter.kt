package com.r3.ncr.api.service.import

import com.r3.ncr.api.client.dto.AssetDataWrapper
import com.r3.ncr.api.dto.ImportExecutionResponse
import com.r3.ncr.api.enums.FileUploadStatus
import com.r3.ncr.api.exception.RecordValidationFailedException
import com.r3.ncr.api.extensions.*
import com.r3.ncr.api.model.Asset
import com.r3.ncr.api.model.ServiceTagUpdates
import com.r3.ncr.api.model.Site
import com.r3.ncr.api.model.enum.AccountSiteStatus
import com.r3.ncr.api.model.enum.AssetType
import com.r3.ncr.api.repository.*
import com.r3.ncr.api.service.AssetService
import com.r3.ncr.api.service.import.AssetInstallBaseExtractBulkImporter.AssetInstallBaseHeader.*
import com.r3.ncr.api.service.import.ImportFieldValidation.*
import com.r3.ncr.api.service.import.data.AssetRecord
import com.r3.ncr.api.service.import.data.toModel
import com.r3.ncr.api.service.import.data.toUpdatedModel
import com.r3.ncr.api.utils.CsvUtils
import com.r3.ncr.cordapp.states.asset.AssetLocationVerificationStatus
import com.r3.ncr.cordapp.states.asset.AssetStatus
import org.apache.commons.csv.CSVFormat
import org.apache.commons.csv.CSVParser
import org.apache.commons.csv.CSVPrinter
import org.apache.commons.csv.CSVRecord
import org.slf4j.Logger
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Value
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor
import org.springframework.stereotype.Component
import java.io.File
import java.time.Duration
import java.time.LocalDateTime
import java.util.concurrent.Future


@Component
class AssetInstallBaseExtractBulkImporter(
    private val fileUploadLogRepository: FileUploadLogRepository,
    private val assetService: AssetService,
    private val assetRepository: AssetRepository,
    private val customerRepository: CustomerRepository,
    private val siteRepository: SiteRepository,
    private val serviceTagUpdatesRepository: ServiceTagUpdatesRepository,
    private val threadPoolTaskExecutor: ThreadPoolTaskExecutor,
    @Value("\${asset-flow-batch-count}") val assetFlowBatchCount: Int
) : BaseBulkImporter() {

    private val logger: Logger = LoggerFactory.getLogger(this::class.java)

    private enum class AssetInstallBaseHeader() {
        ItemInstance, ItemProductId, ItemDescription, ReleaseNumber, Country, OrganizationName, LastVersionLabel, VersionLabelDate, ExternalReference, SerialNumber, PreviousSerialNumber, PreviousProductID, Status, Quantity, StartDate, StartTime, ShippedOnDate, ShippedOnTime, EndDate, EndTime, ReturnByDate, ReturnByTime, ActualReturnDate, ActualReturnTime, PartyName, PartyNumber, AccountNumber, CurrentLocationSiteNumber, CurrentLocationAddress, InstalledAtSiteNumber, InstalledAtAddress, InstalledDate, InstalledTime, SalesOrderNumber, SalesOrderLine, SalesOrderDate, OMInvoiceDate, PurchaseOrderNumber, BOMEnabled, IBTrackable, Sellable, InventoryTrackable, Shippable, SWUpgradeFlag, IPPProductTypeIndicator, ServiceableProduct, SubscriptionProductIndicator, ServiceTag, ContractReference, WarrantyCode, WarrantyEffectiveDate, WarrantyExpirationDate, WOTQuoteNumber, MoveToSite, MoveToCustomer, MoveToDate, ProjectSiteID, SPOTId, OrderType, SystemName, IPPOrderNumber, IPPOrderNumberShipSet, SRNSystemRegistrationNumber, HSRLegacyProductID, HSRLegacyPartyNumber, HSRLegacySiteNumber, SoftwareKeyNumber, SoftwareKeyEffectiveDate, SoftwareKeyExpirationDate, EntitlementExpirationDate, RQSID, ServiceTier, PreviousCustomerNumber, PreviousSiteNumber, ESDLFlag, MediaType, LicenseModel, LicenseStartDate, LicenseEndDate, CITVendor, MDMProductIdentifier, MDMProductDescription, IBStatus

    }

    private enum class ExecutionStatus(val value: String) {
        SUCCESS("Success"),
        FAILED("Fail"),
        SKIPPED("Skipped")
    }

    private data class BatchProcessResult(
        val successCount: Int,
        val failedCount: Int
    )

    private data class PendingSummaryRecord(
        val csvFields: List<String>,
        val executionStatus: ExecutionStatus,
        val executionSummary: String
    )

    private data class PendingBatchFlush(
        val future: Future<BatchProcessResult>,
        val summaryRecords: List<PendingSummaryRecord>
    )

    @Value("\${uploads-dir}")
    private val uploadDir = "uploads"

    override fun processImportFile(
        modifiedBy: String, importFile: File, summaryFile: File, fileId: String,isFullUpload: Boolean
    ): ImportExecutionResponse? {
        var totalSuccessCount = 0
        var totalFailedCount = 0
        var successCount = 0
        var failedCount = 0
        val startTimeStamp = LocalDateTime.now()
        val pendingBatchFlushes = mutableListOf<PendingBatchFlush>()

        validateImportFileLocation(uploadDir, importFile)

        importFile.bufferedReader().use { inBufferedReader ->
            summaryFile.bufferedWriter().use { outBufferedWriter ->
                prepareSummaryHeader(inBufferedReader, outBufferedWriter, 1) //To Skip Source Headers & write

                CSVParser(
                    inBufferedReader, CSVFormat.Builder.create().setHeader(AssetInstallBaseHeader::class.java).build()
                ).use { csvParser ->
                    CSVPrinter(outBufferedWriter, CSVFormat.Builder.create().build()).use { csvPrinter ->
                        val assetMap: MutableMap<String, AssetDataWrapper> = mutableMapOf()
                        val pendingSummaryRecords = mutableListOf<PendingSummaryRecord>()
                        for (csvRecord in csvParser) {
                            if(isResetRequested){
                                // Wait for all async tasks to complete
                                try{
                                    pendingBatchFlushes.forEach { it.future.get() }
                                }catch (e: Exception){
                                    logger.error("Something went wrong while flushing Asset to the ledger" + e.message)
                                }
                                return null
                            }

                            var executionStatus = ExecutionStatus.FAILED
                            var executionSummary = "N/A"
                            var deferSummaryUntilFlush = false
                            try {

                                val assetRecord = createAssetRecord(csvRecord)

                                if (validateRecord(assetRecord)) {
                                    val customer = if (!assetRecord.customerNbr.isNullOrBlank()) {
                                        assetRecord.customerNbr.let { customerRepository.findByCustomerNbr(assetRecord.customerNbr) }
                                    } else null

                                    val site = if (!assetRecord.customerNbr.isNullOrBlank()) {
                                        assetRecord.siteNbr?.let {
                                            siteRepository.findByNcrSiteIdAndCustomerNbr(
                                                assetRecord.siteNbr, assetRecord.customerNbr
                                            )
                                        }
                                    } else null

                                    val asset = assetRepository.findByItemInstance(assetRecord.itemInstanceNbr!!)
                                    var nullifySrReference = false
                                    var assetModel: Asset? = null
                                    if(asset == null){
                                        assetModel = assetRecord.toModel(
                                            modifiedBy, AssetStatus.Initialized, customer, site, mutableSetOf(), fileId
                                        )
                                        executionSummary = "New Record Added, Timestamp: ${LocalDateTime.now()}"
                                        executionStatus = ExecutionStatus.SUCCESS
                                    }else {
                                        //executionSummary = "Record Updated, $changes Timestamp: ${LocalDateTime.now()}"
                                        val changes = getChanges(assetRecord, asset)
                                        if(changes.first){
                                            val currSite = asset.site
                                            assetModel = asset.toUpdatedModel(
                                                modifiedBy = modifiedBy,
                                                status = AssetStatus.Updated,
                                                assetRecord = assetRecord,
                                                updatedCustomer = customer,
                                                updatedSite = site,
                                                fileId = fileId
                                            )

                                            if(asset.site?.ncrSiteId != assetRecord.siteNbr){
                                                assetModel = assetModel.copy(
                                                    scanLatitude = site?.latitude,
                                                    scanLongitude = site?.longitude
                                                )
                                            }

                                            val result = processAutoMove(
                                                assetModel, currSite, assetRecord.siteNbr!!, site
                                            )
                                            assetModel = result.first
                                            nullifySrReference = result.second

                                            val warningMsg = appendWarningMessage(assetRecord, asset)
                                            executionSummary = "Record Updated, $warningMsg ${changes.second} Timestamp: ${LocalDateTime.now()}"
                                            executionStatus = ExecutionStatus.SUCCESS
                                        }else{
                                            val warningMsg = appendWarningMessage(assetRecord, asset)
                                            executionSummary = "Record Unchanged, $warningMsg Timestamp: ${LocalDateTime.now()}"
                                            executionStatus = ExecutionStatus.SKIPPED
                                        }
                                    }

                                    if(assetModel!=null) {
                                        assetMap[assetRecord.itemInstanceNbr] = AssetDataWrapper(
                                            asset = assetModel,
                                            isServiceUpdate = false,
                                            isContractUpdate = false,
                                            nullifySrRef = nullifySrReference
                                        )
                                        val serviceTagUpdateRequestId = completePendingServiceTagChanges(assetModel, modifiedBy)

                                        if(serviceTagUpdateRequestId!=null){
                                            assetMap[assetRecord.itemInstanceNbr] = AssetDataWrapper(
                                                asset = assetModel,
                                                isServiceUpdate = false,
                                                isContractUpdate = false,
                                                serviceTagUpdateRequestId = serviceTagUpdateRequestId,
                                                nullifySrRef = nullifySrReference
                                            )
                                        }else if(assetRecord.serviceTag != asset?.serviceTag){
                                            assetMap[assetRecord.itemInstanceNbr] = AssetDataWrapper(
                                                asset = assetModel,
                                                isServiceUpdate = false,
                                                isContractUpdate = false,
                                                nullifyServiceTagUpdateRequestId = true,
                                                nullifySrRef = nullifySrReference
                                            )
                                        }

                                        // Count as success only after batch ledger sync + off-ledger update completes.
                                        successCount++
                                        deferSummaryUntilFlush = true

                                        // Queue the pending summary record immediately, before the flush-size check runs
                                        val sanitizedCsvFields = csvRecord.map { CsvUtils.escapeAndSanitizeCsvField(it) }.toList()
                                        pendingSummaryRecords.add(
                                            PendingSummaryRecord(
                                                csvFields = sanitizedCsvFields,
                                                executionStatus = executionStatus,
                                                executionSummary = executionSummary
                                            )
                                        )
                                    } else {
                                        // Unchanged records are treated as successful without persistence.
                                        totalSuccessCount++
                                    }
                                } else {
                                    totalFailedCount++
                                    failedCount++
                                }

                                if (assetMap.size == assetFlowBatchCount) {
                                    // Process Asset Flush to Corda Asynchronously
                                    logger.debug("Submitting batch for async flush: pendingSuccessCount=$successCount, pendingFailedCount=$failedCount, batch size=${assetMap.size}")
                                    val currentBatchSummaryRecords = pendingSummaryRecords.toList()
                                    pendingBatchFlushes.add(
                                        PendingBatchFlush(
                                            future = processAssetAndUpdateStatsAsync(assetMap.toMutableMap(), fileId, startTimeStamp, successCount, failedCount),
                                            summaryRecords = currentBatchSummaryRecords
                                        )
                                    )
                                    successCount = 0
                                    failedCount = 0
                                    assetMap.clear()
                                    pendingSummaryRecords.clear()
                                }
                            } catch (e: Exception) {
                                totalFailedCount++
                                failedCount++
                                executionStatus = ExecutionStatus.FAILED
                                executionSummary =
                                    "Cause: " + e.message + " # " + (e.cause?.let { it.toString() + (it.cause ?: "") }
                                        ?: "")
                                logger.warn("Record failed: Cause: " + e.formatMessage())
                            }

                            // Record for deferred processing was already queued in the assetModel != null block,
                            // so we only write records that are not being deferred (failures and unchanged records)
                            if (!deferSummaryUntilFlush) {
                                val sanitizedCsvFields = csvRecord.map { CsvUtils.escapeAndSanitizeCsvField(it) }.toList()
                                csvPrinter.printRecord(
                                    *sanitizedCsvFields.toTypedArray(),
                                    CsvUtils.escapeAndSanitizeCsvField(executionStatus.value),
                                    CsvUtils.escapeAndSanitizeCsvField(executionSummary)
                                )
                            }
                        }
                        if (assetMap.isNotEmpty()) {
                            logger.debug("Submitting final batch for async flush: pendingSuccessCount=$successCount, pendingFailedCount=$failedCount, batch size=${assetMap.size}")
                            pendingBatchFlushes.add(
                                PendingBatchFlush(
                                    future = processAssetAndUpdateStatsAsync(assetMap, fileId, startTimeStamp, successCount, failedCount),
                                    summaryRecords = pendingSummaryRecords.toList()
                                )
                            )
                            pendingSummaryRecords.clear()
                        }

                        // Resolve batch outcomes before closing the summary file so status lines reflect flush result.
                        pendingBatchFlushes.forEach { pendingBatchFlush ->
                            try {
                                val batchResult = pendingBatchFlush.future.get()
                                logger.debug("Batch flush completed: batchSuccessCount=${batchResult.successCount}, batchFailedCount=${batchResult.failedCount}")
                                totalSuccessCount += batchResult.successCount
                                totalFailedCount += batchResult.failedCount

                                val isBatchFlushFailure = batchResult.failedCount > 0 && batchResult.successCount == 0
                                pendingBatchFlush.summaryRecords.forEach { summaryRecord ->
                                    if (isBatchFlushFailure) {
                                        csvPrinter.printRecord(
                                            *summaryRecord.csvFields.toTypedArray(),
                                            CsvUtils.escapeAndSanitizeCsvField(ExecutionStatus.FAILED.value),
                                            CsvUtils.escapeAndSanitizeCsvField(
                                                "Cause: Batch flush failed while syncing to ledger/off-ledger DB"
                                            )
                                        )
                                    } else {
                                        csvPrinter.printRecord(
                                            *summaryRecord.csvFields.toTypedArray(),
                                            CsvUtils.escapeAndSanitizeCsvField(summaryRecord.executionStatus.value),
                                            CsvUtils.escapeAndSanitizeCsvField(summaryRecord.executionSummary)
                                        )
                                    }
                                }
                                logger.info("Updated totals: totalSuccessCount=$totalSuccessCount, totalFailedCount=$totalFailedCount")
                            } catch (e: Exception) {
                                logger.error("Error while collecting async Asset flush result: " + e.message, e)
                            }
                        }
                    }
                }
            }
        }

        return ImportExecutionResponse(
            FileUploadStatus.Completed,
            totalSuccessCount,
            totalFailedCount,
            startTimeStamp,
            Duration.between(startTimeStamp, LocalDateTime.now()).toMillis(),
            FileUploadStatus.Completed.name
        )
    }

    private fun processAutoMove(
        asset: Asset, currSite: Site?, uploadedSiteNbr: String, newSite: Site? = null
    ): Pair<Asset, Boolean>{
        val scanCount = asset.currentLocationScanCount
        val currSiteNbr = currSite?.ncrSiteId
        val suggestedSiteNbr = asset.suggestedSite?.ncrSiteId

        if(scanCount >= 2){
            return if(asset.autoMoved && suggestedSiteNbr == uploadedSiteNbr) {
                // Case 1, 4
                Pair(asset.copy(
                    currentLocationScanCount = 0,
                    locationVerificationStatus = AssetLocationVerificationStatus.AutoMoveComplete,
                    suggestedSite = null,
                    autoMoved = false,
                    prevIBSite = null,
                    scanLatitude = newSite?.latitude,
                    scanLongitude = newSite?.longitude
                ), false)
            }else if(asset.autoMoved && asset.prevIBSite?.ncrSiteId == uploadedSiteNbr){
                // case 6
                Pair(asset.copy(site = currSite), false)
            }
            else if(currSiteNbr != uploadedSiteNbr){
                Pair(asset.copy(
                    currentLocationScanCount = 0,
                    locationVerificationStatus = AssetLocationVerificationStatus.UnVerified,
                    suggestedSite = null,
                    autoMoved = false,
                    prevIBSite = null
                ), true)
            }
            else{
                Pair(asset, false)
            }
        }else if(scanCount == 1){
            return if(currSiteNbr == uploadedSiteNbr) {
                // Case 6, 8
                Pair(asset, false)
            }else{
                // Case 2, 3, 7
                 Pair(asset.copy(
                    currentLocationScanCount = 0,
                    locationVerificationStatus = AssetLocationVerificationStatus.UnVerified,
                    suggestedSite = null,
                    prevIBSite = null
                ), true)
            }
        }else{
            return if(currSiteNbr == uploadedSiteNbr) {
                Pair(asset, false)
            }else{
                Pair(asset.copy(
                    locationVerificationStatus = AssetLocationVerificationStatus.UnVerified,
                    prevIBSite = null
                ), true)
            }
        }
    }


    private fun completePendingServiceTagChanges(asset: Asset?, modifiedBy: String): String?{
        // update service_tag_updates status to COMPLETED if the service tag is updated by IB file
        if(asset?.id == null) return null

        val existingServiceTagUpdatesRecord =
            serviceTagUpdatesRepository.findByAssetIdAndStatus(asset.id, ServiceTagUpdates.ServiceTagUpdateStatus.PendingSync)
                ?: return null

        // update service_tag_updates status to DELETED if the asset is deleted
        if(asset.ibStatus == com.r3.ncr.cordapp.states.asset.IBStatus.D){
            existingServiceTagUpdatesRecord.status = ServiceTagUpdates.ServiceTagUpdateStatus.AssetDeleted
            existingServiceTagUpdatesRecord.updateCompletedBy = modifiedBy
            existingServiceTagUpdatesRecord.updateCompleteTimestamp = LocalDateTime.now()
            serviceTagUpdatesRepository.save(existingServiceTagUpdatesRecord)

            return null
        }

        if (existingServiceTagUpdatesRecord.newServiceTag != asset.serviceTag) return null
        existingServiceTagUpdatesRecord.status = ServiceTagUpdates.ServiceTagUpdateStatus.Completed
        existingServiceTagUpdatesRecord.updateCompletedBy = modifiedBy
        existingServiceTagUpdatesRecord.updateCompleteTimestamp = LocalDateTime.now()
        return serviceTagUpdatesRepository.save(existingServiceTagUpdatesRecord).id
    }

    private fun createAssetRecord(csvRecord: CSVRecord): AssetRecord {
        return AssetRecord(
            assetType = AssetType.ATM,
            itemInstanceNbr = csvRecord.get(ItemInstance),
            productId = csvRecord.get(ItemProductId),
            serialNbr = csvRecord.get(SerialNumber),
            assetDescription = csvRecord.get(ItemDescription),
            softwareKeyId = csvRecord.get(SoftwareKeyNumber),
            externalRefNbr = csvRecord.get(ExternalReference),
            customerNbr = csvRecord.get(PartyNumber),
            siteNbr = csvRecord.get(InstalledAtSiteNumber),
            serviceTag = csvRecord.get(ServiceTag),
            installedAtAddress = csvRecord.get(InstalledAtAddress),
            installedTs = csvRecord.get(InstalledDate),
            previousCustomerNbr = csvRecord.get(PreviousCustomerNumber),
            previousSiteNbr = csvRecord.get(PreviousSiteNumber),
            country = csvRecord.get(Country),
            ibStatus = enumValueOfOrNull(csvRecord.get(IBStatus), com.r3.ncr.cordapp.states.asset.IBStatus.OTHER)
                ?:com.r3.ncr.cordapp.states.asset.IBStatus.OTHER
        )
    }

    private fun processAssetAndUpdateStatsAsync(
        assetMap: MutableMap<String, AssetDataWrapper>,
        fileId: String,
        startTimeStamp: LocalDateTime,
        successCount: Int,
        failedCount: Int
    ): Future<BatchProcessResult> {
        return threadPoolTaskExecutor.submit<BatchProcessResult> {
            try {
                logger.debug("Starting async flush for batch: ${assetMap.size} assets (pending success=$successCount, pending fail=$failedCount)")
                processAssetAndUpdateStats(assetMap, fileId, startTimeStamp, successCount, failedCount)
                logger.debug("Async flush SUCCEEDED: batch of ${assetMap.size} assets. Returning success=$successCount, fail=0")
                BatchProcessResult(successCount = successCount, failedCount = 0)
            }catch(e: Exception) {
                logger.error("Async flush FAILED for batch of ${assetMap.size} assets with exception: ${e.message}. Returning success=0, fail=$successCount", e)
                BatchProcessResult(successCount = 0, failedCount = successCount)
            }
        }
    }

    private fun appendWarningMessage(assetRecord: AssetRecord, asset: Asset): String {
        val message = StringBuilder()
        if(assetRecord.productId != asset.productId || assetRecord.serialNbr != asset.serialNbr){
            message.append("Warning: ")
        }

        if(assetRecord.productId != asset.productId){
            message.append("Product Id cannot be updated. ")
        }
        if(assetRecord.serialNbr != asset.serialNbr){
            message.append("Serial Number cannot be updated. ")
        }
        return message.toString()
    }

    private fun getChanges(assetRecord: AssetRecord, asset: Asset): Pair<Boolean, String> {
        var isUpdate = false
        val changes = StringBuilder("Line has been updated. ")
        if(assetRecord.country != asset.country){
            isUpdate= true
            changes.append("[Country Code]: ${asset.country} -> ${assetRecord.country} ")
        }
        if(assetRecord.customerNbr != asset.customer?.customerNbr){
            isUpdate= true
            changes.append("[Crnt Loc Cust Nbr]: ${asset.customer?.customerNbr} -> ${assetRecord.customerNbr} ")
        }
        if(assetRecord.siteNbr != asset.site?.ncrSiteId){
            isUpdate= true
            changes.append("[Install Loc Cust Site Nbr]: ${asset.site?.ncrSiteId} -> ${assetRecord.siteNbr} ")
        }
        if(assetRecord.installedTs?.toDate() != asset.installedTs?.toLocalDate()){
            isUpdate= true
            changes.append("[Install Date]: ${asset.installedTs?.toLocalDate()} -> ${assetRecord.installedTs} ")
        }
        if(assetRecord.externalRefNbr != asset.externalRefNbr){
            isUpdate= true
            changes.append("[External Reference Nbr]: ${asset.externalRefNbr} -> ${assetRecord.externalRefNbr} ")
        }
        if(assetRecord.serviceTag != asset.serviceTag){
            isUpdate= true
            changes.append("[Service Tag]: ${asset.serviceTag} -> ${assetRecord.serviceTag} ")
        }
        if(assetRecord.previousCustomerNbr!= asset.previousCustomerNbr){
            isUpdate= true
            changes.append("[Prev Cust Nbr]: ${asset.previousCustomerNbr} -> ${assetRecord.previousCustomerNbr} ")
        }
        if(assetRecord.previousSiteNbr != asset.previousSiteNbr){
            isUpdate= true
            changes.append("[IB Prev Site Nbr]: ${asset.previousSiteNbr} -> ${assetRecord.previousSiteNbr} ")
        }
        if(assetRecord.ibStatus != asset.ibStatus){
            isUpdate= true
            changes.append("[IB Status]: ${asset.ibStatus} -> ${assetRecord.ibStatus} ")
        }

        if(asset.suggestedSite?.ncrSiteId == assetRecord.siteNbr){
            isUpdate= true
        }

        return Pair(isUpdate, changes.toString())
    }

    private fun processAssetAndUpdateStats(
        assetMap: MutableMap<String, AssetDataWrapper>,
        fileId: String,
        startTimeStamp: LocalDateTime,
        successCount: Int,
        failedCount: Int
    ) {
        assetService.onLedgerAssetCreateUpdate(assetMap, true)
        fileUploadLogRepository.updateProgressStatusIncremental(
            fileId = fileId,
            progressStatus = FileUploadStatus.InProgress,
            successCount = successCount,
            failedCount = failedCount,
            executionTime = Duration.between(startTimeStamp, LocalDateTime.now()).toMillis()
        )
        logger.debug("${successCount + failedCount} Record processed successCount: $successCount failedCount: $failedCount")
    }

    private fun validateRecord(assetRecord: AssetRecord): Boolean {
        val errorMessage = StringBuilder()
        try {
            errorMessage.append(listOf(
                assetRecord.itemInstanceNbr.validate(
                    fieldName = "Item Instance Nbr",
                    mandatory = true,
                    maxLen = ItemInstanceNbrValidation.maxLength,
                    minLen = ItemInstanceNbrValidation.minLength
                ), assetRecord.productId.validate(
                    fieldName = "Item",
                    maxLen = ProductIdValidation.maxLength,
                    minLen = ProductIdValidation.minLength
                ), assetRecord.serialNbr.validate(
                    fieldName = "Serial Nbr",
                    maxLen = SerialNbrValidation.maxLength,
                    minLen = SerialNbrValidation.minLength
                ), assetRecord.assetDescription.validate(
                    fieldName = "Item Description", maxLen = 180, minLen = 5
                ), assetRecord.softwareKeyId.validate(
                    fieldName = "SoftwareKey", maxLen = 15
                ), assetRecord.externalRefNbr.validate(
                    fieldName = "ExternalRefNbr", maxLen = 30
                ), assetRecord.customerNbr.validate(
                    fieldName = "Customer Nbr",
                    maxLen = CustomerNbrValidation.maxLength,
                    minLen = CustomerNbrValidation.minLength,
                    rules = CustomerNbrValidation.rules
                ), assetRecord.siteNbr.validate(
                    fieldName = "Installed At Site Number", maxLen = 15, minLen = 3
                ), assetRecord.installedAtAddress.validate(
                    fieldName = "Installed At Address", maxLen = 200
                ), assetRecord.serviceTag.validate(
                    fieldName = "ServiceTag", maxLen = 40
                ), assetRecord.previousCustomerNbr.validate(
                    fieldName = "Previous Customer Number",
                    maxLen = CustomerNbrValidation.maxLength,
                    minLen = CustomerNbrValidation.minLength,
                    rules = CustomerNbrValidation.rules
                ), assetRecord.previousSiteNbr.validate(
                    fieldName = "PreviousSiteNbr",
                    maxLen = SiteNbrValidation.maxLength,
                    minLen = SiteNbrValidation.minLength,
                    rules = SiteNbrValidation.rules
                ), assetRecord.installedTs.validate(
                    fieldName = "Installed Date", rules = listOf(ValidationRule.Date)
                )
            ).filter { it.message.isNotEmpty() }.joinToString { it.message })

            if (!assetRecord.customerNbr.isNullOrBlank() && customerRepository.findByCustomerNbr(assetRecord.customerNbr) == null) {
                errorMessage.append(" # Customer Nbr ${assetRecord.customerNbr} is not available. Try uploading Customer datasheet first")
            }

            if (!assetRecord.siteNbr.isNullOrBlank()){
                val site = siteRepository.findByNcrSiteId(assetRecord.siteNbr)
                if(site == null || site.accountSiteStatusCode == AccountSiteStatus.I) {
                    errorMessage.append(" # NCR Site Id ${assetRecord.siteNbr} is not available. Try uploading Site datasheet first")
                }
            }

        } catch (e: Exception) {
            throw RecordValidationFailedException(" # Record validation failed. " + errorMessage + e.formatMessage())
        }

        if (errorMessage.isNotBlank()) {
            throw RecordValidationFailedException(errorMessage.toString())
        }
        return true
    }

}