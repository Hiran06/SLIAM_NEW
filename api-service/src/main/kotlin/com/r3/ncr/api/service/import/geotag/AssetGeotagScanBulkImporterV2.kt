package com.r3.ncr.api.service.import.geotag

import com.r3.ncr.api.client.dto.AssetDataWrapper
import com.r3.ncr.api.client.dto.toAssetData
import com.r3.ncr.api.dto.ImportExecutionResponse
import com.r3.ncr.api.enums.FileUploadStatus
import com.r3.ncr.api.exception.GeoTagMissingException
import com.r3.ncr.api.extensions.formatMessage
import com.r3.ncr.api.extensions.toLocalDateTime
import com.r3.ncr.api.model.Asset
import com.r3.ncr.api.model.AssetScanData
import com.r3.ncr.api.model.Customer
import com.r3.ncr.api.model.Site
import com.r3.ncr.api.model.enum.AccountSiteStatus
import com.r3.ncr.api.repository.AssetRepository
import com.r3.ncr.api.repository.AssetScanDataRepository
import com.r3.ncr.api.repository.FileUploadLogRepository
import com.r3.ncr.api.repository.SiteRepository
import com.r3.ncr.api.service.AssetAuditService
import com.r3.ncr.api.service.AssetService
import com.r3.ncr.api.service.GeoTagScanProcessingStatus
import com.r3.ncr.api.service.import.cfs.ExecutionStats
import com.r3.ncr.api.service.import.data.AssetScanRecord
import com.r3.ncr.api.service.support.CachingService
import com.r3.ncr.api.utils.CsvUtils
import com.r3.ncr.cordapp.states.asset.AssetData
import com.r3.ncr.cordapp.states.asset.AssetLocationVerificationStatus
import com.r3.ncr.cordapp.states.asset.ContractUniqueId
import org.apache.commons.csv.CSVFormat
import org.apache.commons.csv.CSVParser
import org.apache.commons.csv.CSVPrinter
import org.slf4j.Logger
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Value
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.stereotype.Component
import java.io.File
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.util.UUID
import kotlin.collections.forEach

@Component
class AssetGeotagScanBulkImporterV2(
    private val assetAuditService: AssetAuditService,
    private val fileUploadLogRepository: FileUploadLogRepository,
    private val assetRepository: AssetRepository,
    private val assetScanDataRepository: AssetScanDataRepository,
    private val siteRepository: SiteRepository,
    private val cachingService: CachingService,
    private val assetService: AssetService
): AssetGeotagScanBulkImporterBase() {
    private val logger: Logger = LoggerFactory.getLogger(this::class.java)

    @Value("\${uploads-dir}")
    private val uploadDir = "uploads"

    @Value("\${valid-address-radius}")
    private val validAddressRadius: String = "0.3"

    private val BATCH_SIZE = 200
    private val executionResultBuffer = mutableListOf<ExecutionResult?>()
    private var assetCache = mutableMapOf<String, Asset>()
    private val assetScanDataCache = mutableListOf<AssetScanData>()
    private val assetBatch = mutableMapOf<String, List<AssetWrapper>>()
    private val allAssetBatch = mutableListOf<Pair<String, LocalDate>>()
    private val scanDataMap = mutableMapOf<String, AssetScanData>()
    private val offLedgerAssetBatch = mutableMapOf<String, List<Asset>>()

    override fun processImportFile(
        modifiedBy: String,
        importFile: File,
        summaryFile: File,
        fileId: String,
        isFullUpload: Boolean
    ): ImportExecutionResponse? {
        try {
            validateImportFileLocation(uploadDir, importFile)

            val startTimeStamp = LocalDateTime.now()
            var successCount = -1
            var failedCount = -1
            var isReset = false
            cleanUp()

            importFile.bufferedReader().use { inBufferedReader ->
                summaryFile.bufferedWriter().use { outBufferedWriter ->
                    prepareSummaryHeader(inBufferedReader, outBufferedWriter, 1) //To Skip Source Headers & write

                    CSVParser(
                        inBufferedReader,
                        CSVFormat.Builder.create().setHeader(AssetGeoTagScanHeader::class.java).build()
                    ).use { csvParser ->
                        CSVPrinter(outBufferedWriter, CSVFormat.Builder.create().build()).use { csvPrinter ->
                            val executionStats =
                                processImport(csvParser, csvPrinter, fileId, modifiedBy, startTimeStamp)
                            if (executionStats == null) isReset = true
                            else {
                                successCount = executionStats.successCount
                                failedCount = executionStats.failedCount
                            }
                        }
                    }
                }
            }

            cleanUp()
            return if (isReset) {
                null
            } else {
                ImportExecutionResponse(
                    status = FileUploadStatus.Completed,
                    successCount = successCount,
                    failedCount = failedCount,
                    startTimestamp = startTimeStamp,
                    executionTime = Duration.between(startTimeStamp, LocalDateTime.now()).toMillis(),
                    description = FileUploadStatus.Completed.name
                )
            }
        }catch (e: Exception){
            logger.error("Error while processing Geo Tag import file: ${e.formatMessage()} ")
            return null
        }
    }

    private fun cleanUp(){
        executionResultBuffer.clear()
        assetCache.clear()
        assetScanDataCache.clear()
        assetBatch.clear()
    }

    private fun processImport(
        csvParser: CSVParser, csvPrinter: CSVPrinter, fileId: String, modifiedBy: String, startTimeStamp: LocalDateTime
    ): ExecutionStats? {
        try {
            var executionStats = ExecutionStats(0, 0, startTimeStamp)
            val batch = mutableListOf<BatchRecord?>()

            for (csvRecord in csvParser) {
                try {
                    if (isResetRequested) {
                        assetAuditService.waitForFlushAssets()
                        return null
                    }

                    val assetScanRecord = createAssetScanRecord(csvRecord)
                    validateRecord(assetScanRecord)
                    batch.add(BatchRecord(csvRecord, assetScanRecord))
                    executionResultBuffer.add(null)

                } catch (e: Exception) {
                    batch.add(null)
                    executionResultBuffer.add(
                        ExecutionResult(
                            ExecutionStatus.FAILED,
                            StringBuilder("Cause: " + e.message + (e.cause?.let {
                                " # " + it.toString() + (it.cause ?: "")
                            } ?: "")),
                            csvRecord
                        )
                    )
                    logger.info("Record failed: Cause: " + e.formatMessage())
                }
                if (batch.size == BATCH_SIZE) {
                    executionStats = processBatch(batch, executionStats, fileId, modifiedBy, csvPrinter)
                }
            }
            if (batch.isNotEmpty()) {
                executionStats = processBatch(batch, executionStats, fileId, modifiedBy, csvPrinter)
            }

            return executionStats
        }catch (e: Exception){
            logger.error("Error while processing import file: ${e.formatMessage()} ")
            return null
        }
    }

    private fun processBatch(
        batchRecords: MutableList<BatchRecord?>, executionStats: ExecutionStats,
        fileId: String, modifiedBy: String, csvPrinter: CSVPrinter
    ): ExecutionStats {
        loadBatchData(batchRecords)

        batchRecords.forEachIndexed { index, batchRecord ->
            try {
                if (batchRecord == null) executionStats.failedCount++
                else {
                    processRecord(batchRecord, modifiedBy, index)
                    executionStats.successCount++
                }
            }catch (ge: GeoTagMissingException){
                executionStats.successCount++
                executionResultBuffer[index] = ExecutionResult(
                    ExecutionStatus.SUCCESS,
                    StringBuilder("Warning: " + ge.message + " # " + (ge.cause?.let { it.toString() + (it.cause ?: "") } ?: "")),
                    batchRecord!!.csvRecord
                )
                logger.info("Record processed with error: Cause: " + ge.formatMessage())
            }catch (e: Exception){
                executionStats.failedCount++
                executionResultBuffer[index] = ExecutionResult(
                    ExecutionStatus.FAILED,
                    StringBuilder("Cause: " + e.message + (e.cause?.let { " # " + it.toString() + (it.cause ?: "") }?: "")),
                    batchRecord!!.csvRecord
                )
                logger.info("Record Validation Failed: Cause: " +e.formatMessage())
            }
        }

        try {
            flushAssetScanData()
            updateLedger()
            updateScannedTimeStamps()
            updateExecutionStats(fileId, executionStats.successCount, executionStats.failedCount, executionStats.startTimeStamp)
            flushExecutionSummary(executionResultBuffer, csvPrinter)
            executionResultBuffer.clear()
            batchRecords.clear()
            scanDataMap.clear()
        } catch (e: Exception) {
            logger.error("Error while flushing batch data to ledger: ${e.formatMessage()} ")
        }

        return executionStats
    }

    private fun updateScannedTimeStamps() {
        val assetScanMap = mutableMapOf<LocalDate, MutableList<String>>()
        allAssetBatch.forEach { (assetId, scanDate) ->
            assetScanMap.getOrPut(scanDate) { mutableListOf() }.add(assetId)
        }
        assetScanMap.forEach { (scanDate, assetIds) ->
            assetRepository.updateScannedTimeStampAndScanProcessRequired(assetIds, scanDate)
        }
        allAssetBatch.clear()
    }

    private fun updateLedger(){
        val tracker = mutableMapOf<String?, Int>()
        val buckets = mutableMapOf<Int, MutableList<AssetWrapper>>()

        for (assetWrapperList in assetBatch.values) {
            for (assetWrapper in assetWrapperList) {
                val itemInstance = assetWrapper.asset.itemInstance

                val index = tracker.getOrDefault(itemInstance, 0)
                buckets.getOrPut(index) { mutableListOf() }.add(assetWrapper)
                tracker[itemInstance] = index + 1
            }
        }

        val assetDataList = prepareAssetDataForLedger(buckets.values.toList())
        assetService.onLedgerAssetUpdateForMove(assetDataList, assetBatch.values.flatten().map { it.asset }.associateBy { it.itemInstance!! })
        assetBatch.clear()
    }

    private fun prepareAssetDataForLedger(assetsList: List<MutableList<AssetWrapper>>): List<List<AssetData>>{
        return assetsList.map {
            it.map { assetWrapper ->
                assetWrapper.asset.toAssetData(
                    isServiceUpdate = false,
                    isContractUpdate = false,
                    srRef = scanDataMap[assetWrapper.taskNbr + "_" + assetWrapper.srNbr]?.id,
                    appendSrRef = assetWrapper.appendSrRef,
                    nullifySrRef = assetWrapper.nullifySrRef,
                    locationHistoryUpdate = assetWrapper.locationHistoryUpdate
                )
            }
        }
    }

    private fun loadBatchData(batchRecords: MutableList<BatchRecord?>){
        val serialList = mutableListOf<String>()
        batchRecords.forEach { record ->
            record?.assetScanRecord?.serialNbr?.let {serialList.add(record.assetScanRecord.serialNbr)}
        }
        val assets = assetRepository.findAllBySerialNbr(serialList)
        assetCache = assets.associateBy { it.serialNbr!! + "_" + (it.productId?:"") }.toMutableMap()
    }

    private fun processRecord(
        batchRecord: BatchRecord, modifiedBy: String, index: Int
    ){
        val scanTimeStamp = batchRecord.assetScanRecord.endDate!!
            .toLocalDateTime(arrayOf("dd/MM/yy", "dd/MM/yyyy", "dd-MMM-yy", "dd-MMM-yyyy"))
            .toLocalDate()
        val asset = assetCache[batchRecord.assetScanRecord.serialNbr + "_" + (batchRecord.assetScanRecord.pid?:"")]
            ?: throw DataIntegrityViolationException("Asset [Pid: ${batchRecord.assetScanRecord.pid}] [SerialNbr: ${batchRecord.assetScanRecord.serialNbr}] does not exist")

        if (asset.lastScannedTimeStamp != null && asset.lastScannedTimeStamp.isAfter(scanTimeStamp)) {
            throw DataIntegrityViolationException("Asset[Last Scanned TimeStamp (${asset.lastScannedTimeStamp}) > Current Scan TimeStamp(${batchRecord.assetScanRecord.endDate})]")
        }

        val processingStatus = performScannedLocationAudit(
            asset.id!!,
            modifiedBy,
            scanTimeStamp,
            batchRecord.assetScanRecord
        )

        executionResultBuffer[index] = ExecutionResult(
                ExecutionStatus.SUCCESS,
                StringBuilder(processingStatus.toString()),
                batchRecord.csvRecord
            )
    }

    private fun performScannedLocationAudit(
        assetId: String, modifiedBy: String, scanTimeStamp: LocalDate, assetScanRecord: AssetScanRecord
    ): GeoTagScanProcessingStatus?{
        val asset: Asset = assetBatch[assetId]?.lastOrNull()?.asset?:assetRepository.findById(assetId).get()
        val scannedLatitude = assetScanRecord.scanLatitude!!
        val scannedLongitude = assetScanRecord.scanLongitude!!
        val taskNbr = assetScanRecord.taskNbr!!
        val srNbr = assetScanRecord.srNbr!!

        allAssetBatch.add(asset.id!! to scanTimeStamp)

        val processingStatus =
            if (asset.site != null && (asset.site!!.latitude.isNullOrBlank() || asset.site!!.longitude.isNullOrBlank())) {
                logger.debug("Site Geotag Missing. Site Id: " + asset.site!!.ncrSiteId)
                GeoTagScanProcessingStatus.SiteGeoTagMissing
            }
            else if(scannedLatitude.isBlank() || scannedLongitude.isBlank()){
                GeoTagScanProcessingStatus.TaskGeoTagMissing
            }
            else if (asset.site != null && isScanGeotagWithinPrescribedGeotag(
                    asset.site.latitude!!, asset.site.longitude!!, scannedLatitude, scannedLongitude, validAddressRadius.toDouble()
                )
            )
            {
                logger.debug("Scan Within Range of the Asset's existing site")
                if(asset.locationVerificationStatus == AssetLocationVerificationStatus.UnVerified
                    || asset.locationVerificationStatus == AssetLocationVerificationStatus.AutoMoveComplete
                    || asset.currentLocationScanCount == 1){

                    saveAssetScanData(assetScanRecord, modifiedBy)
                    assetBatch[asset.id] = (assetBatch[asset.id] ?: emptyList()) + AssetWrapper(
                        asset.copy(
                            updatedBy = modifiedBy,
                            lastScannedTimeStamp = scanTimeStamp,
                            locationVerificationStatus = AssetLocationVerificationStatus.Verified,
                            scanLatitude = scannedLatitude,
                            scanLongitude = scannedLongitude,
                            newLocationScan = false,
                            previousSiteNbr = asset.site.ncrSiteId,
                            previousCustomerNbr = asset.customer?.customerNbr,
                            currentLocationScanCount = 0,
                            suggestedSite = null
                        ),
                        taskNbr = taskNbr,
                        srNbr = srNbr,
                        nullifySrRef = false,
                        locationHistoryUpdate = asset.locationVerificationStatus != AssetLocationVerificationStatus.Verified
                    )
                }
                GeoTagScanProcessingStatus.GeotagVerifiedSite
            } else {
                val site = findCustomerSiteInScannedRange(
                    asset.customer!!, scannedLatitude, scannedLongitude, asset.site, asset.suggestedSite, asset.currentLocationScanCount
                ) //Check if any matching site exist from existing Customer Site's
                if (site != null) {
                    val status = if((asset.currentLocationScanCount == 0) || (asset.currentLocationScanCount == 1 && asset.suggestedSite?.ncrSiteId != site.ncrSiteId)) {
                        handleFirstMoveScan(asset, site, scanTimeStamp, assetScanRecord, modifiedBy)
                    }
                    else{
                        handleConsecutiveMoveScan(asset, site, scanTimeStamp, assetScanRecord, modifiedBy)
                    }
                    saveAssetScanData(assetScanRecord, modifiedBy)
                    status
                } else {
                    validateUpdateNewScannedLocation(asset, scannedLatitude, scannedLongitude, taskNbr, srNbr)
                    GeoTagScanProcessingStatus.UnknownLocationScanned
                }
            }
        return processingStatus
    }

    private fun handleFirstMoveScan(
        asset: Asset, site: Site,  scanTimeStamp: LocalDate, assetScanRecord: AssetScanRecord, modifiedBy: String
    ): GeoTagScanProcessingStatus{
        val scannedLatitude = assetScanRecord.scanLatitude!!
        val scannedLongitude = assetScanRecord.scanLongitude!!
        val taskNbr = assetScanRecord.taskNbr!!
        val srNbr = assetScanRecord.srNbr!!

        assetBatch[asset.id!!] = (assetBatch[asset.id] ?: emptyList()) + AssetWrapper(
            asset.copy(
                currentLocationScanCount = 1,
                suggestedSite = site,
                updatedBy = modifiedBy,
                lastScannedTimeStamp = scanTimeStamp,
                scanLatitude = scannedLatitude,
                scanLongitude = scannedLongitude,
                newLocationScan = false
            ),
            taskNbr =  taskNbr,
            srNbr = srNbr,
            locationHistoryUpdate = false
        )
        return GeoTagScanProcessingStatus.PotentialAutoMove
    }

    private fun handleConsecutiveMoveScan(
        asset: Asset, site: Site,  scanTimeStamp: LocalDate, assetScanRecord: AssetScanRecord, modifiedBy: String
    ): GeoTagScanProcessingStatus{
        val scannedLatitude = assetScanRecord.scanLatitude!!
        val scannedLongitude = assetScanRecord.scanLongitude!!
        val taskNbr = assetScanRecord.taskNbr!!
        val srNbr = assetScanRecord.srNbr!!

        assetBatch[asset.id!!] = (assetBatch[asset.id] ?: emptyList()) + AssetWrapper(
            asset.copy(
                autoMoved = true,
                currentLocationScanCount = 2,
                suggestedSite = site,
                prevIBSite = asset.site,
                site = site,
                updatedBy = modifiedBy,
                lastScannedTimeStamp = scanTimeStamp,
                locationVerificationStatus = AssetLocationVerificationStatus.Verified,
                scanLatitude = scannedLatitude,
                scanLongitude = scannedLongitude,
                newLocationScan = false
            ),
            taskNbr = taskNbr,
            srNbr = srNbr,
            appendSrRef = true,
            locationHistoryUpdate = true
        )

        return GeoTagScanProcessingStatus.AutoMoved
    }

    private fun validateUpdateNewScannedLocation(asset: Asset, scannedLatitude: String, scannedLongitude: String, taskNbr: String, srNbr: String) {
        //Update first new unknown location scan if no new location scan already exists for this asset
        if (asset.scanLatitude.isNullOrBlank() || asset.scanLongitude.isNullOrBlank()) {
            assetRepository.updateScannedLatitudeLongitude(asset.id!!, scannedLatitude, scannedLongitude)
            updateAssetBatch(asset, scannedLatitude, scannedLongitude, false, taskNbr, srNbr)
        } else {
            //Check for 2nd unknown scan is in near-proximity or same to last Scanned location
            // if not then update new location scan as first new scan
            // else mark the asset for new location scan and action Required flagged for user to create new Site/Location
            val diffDistance = haversineDistance(
                scannedLatitude.toDouble(),
                scannedLongitude.toDouble(),
                asset.scanLatitude.toDouble(),
                asset.scanLongitude.toDouble()
            )
            if (diffDistance > validAddressRadius.toDouble()) {
                // Since the 2nd unknown scan is away by more than the prescribed limit from the first Unknown scan,
                // it will be treated as a New Unknown Scan
                assetRepository.updateScannedLatitudeLongitude(asset.id!!, scannedLatitude, scannedLongitude)
                updateAssetBatch(asset, scannedLatitude, scannedLongitude, false, taskNbr, srNbr)
            } else {
                assetRepository.setUnknownLocationScannedAndActionRequired(
                    assetId = asset.id!!,
                    scanLatitude = scannedLatitude,
                    scanLongitude = scannedLongitude,
                    newLocationScan = true
                )
                updateAssetBatch(asset, scannedLatitude, scannedLongitude, true, taskNbr, srNbr)
            }
        }

    }

    private fun updateAssetBatch(asset: Asset, scannedLatitude: String, scannedLongitude: String, newLocationScan: Boolean, taskNbr: String, srNbr: String){
        if(asset.autoMoved && newLocationScan){
            assetBatch[asset.id!!] = (assetBatch[asset.id] ?: emptyList()) + AssetWrapper(
                asset.copy(
                    scanLatitude = scannedLatitude,
                    scanLongitude = scannedLongitude,
                    newLocationScan = true,
                    currentLocationScanCount = 0,
                    suggestedSite = null,
                    autoMoved = false,
                    site = asset.prevIBSite
                ),
                taskNbr = taskNbr,
                srNbr = srNbr,
                nullifySrRef = true,
                locationHistoryUpdate = false
            )
        }else if(asset.currentLocationScanCount == 1){
            assetBatch[asset.id!!] = (assetBatch[asset.id] ?: emptyList()) + AssetWrapper(
                asset.copy(
                    scanLatitude = scannedLatitude,
                    scanLongitude = scannedLongitude,
                    newLocationScan = false,
                    currentLocationScanCount = 0,
                    suggestedSite = null,
                ),
                taskNbr = taskNbr,
                srNbr = srNbr,
                nullifySrRef = true,
                locationHistoryUpdate = false
            )
        }else{
            assetBatch[asset.id]?.let { wrappers ->
                if (wrappers.isNotEmpty()) {
                    val lastWrapper = wrappers.last()
                    assetBatch[asset.id!!] = wrappers.dropLast(1) + AssetWrapper(
                        lastWrapper.asset.copy(
                            scanLatitude = scannedLatitude,
                            scanLongitude = scannedLongitude,
                            newLocationScan = false
                        ),
                        taskNbr = lastWrapper.taskNbr,
                        srNbr = lastWrapper.srNbr,
                        locationHistoryUpdate = false
                    )
                }
            }
        }
    }

    private fun findCustomerSiteInScannedRange(
        customer: Customer, scannedLatitude: String, scannedLongitude: String, currSite: Site?, currScanSite: Site?, scanCount: Int = 0
    ): Site? {
        val customerSiteList = cachingService.getCustomerSiteCache(customer.customerNbr!!)
        val filteredSites = customerSiteList?.filter {
            (!it.latitude.isNullOrBlank() && !it.longitude.isNullOrBlank()) &&
                it.siteStatusCode != AccountSiteStatus.I &&
                !(currSite != null && ((it.addressLine1!= null && it.addressLine1.equals(currSite.addressLine1, ignoreCase = true)) ||
                    ((it.city!= null && it.city.equals(currSite.city, ignoreCase = true)) &&
                     (it.postalCode!= null && it.postalCode.take(5).equals(currSite.postalCode?.take(5), ignoreCase = true)) &&
                     (it.addressLine1!= null && it.addressLine1.take(4).equals(currSite.addressLine1?.take(4), ignoreCase = true) ))
                ))
        }
        if(scanCount == 1){
            val siteRecord = filteredSites?.firstOrNull { it.siteNbr == currScanSite?.ncrSiteId }
            if(siteRecord != null){
                if(isScanGeotagWithinPrescribedGeotag(
                    siteRecord.latitude!!, siteRecord.longitude!!, scannedLatitude, scannedLongitude, validAddressRadius.toDouble()
                )){
                    return siteRepository.findByNcrSiteId(siteRecord.siteNbr)
                }
            }
        }
        return filteredSites
            ?.firstOrNull { siteRecord ->
                isScanGeotagWithinPrescribedGeotag(
                    siteRecord.latitude!!, siteRecord.longitude!!, scannedLatitude, scannedLongitude, validAddressRadius.toDouble()
                )
            }?.let { siteRecord ->
                siteRepository.findByNcrSiteId(siteRecord.siteNbr)
            }
    }

    private fun saveAssetScanData(assetScanRecord: AssetScanRecord, modifiedBy: String){
        val scanData = AssetScanData(
            id = UUID.randomUUID().toString(),
            srNbr = assetScanRecord.srNbr,
            taskNbr = assetScanRecord.taskNbr,
            endDate = assetScanRecord.endDate?.toLocalDateTime(arrayOf("dd/MM/yy", "dd/MM/yyyy", "dd-MMM-yy", "dd-MMM-yyyy"))
                ?.toLocalDate(),
            serialNbr = assetScanRecord.serialNbr,
            pid = assetScanRecord.pid,
            latitude = assetScanRecord.scanLatitude?.toFloatOrNull(),
            longitude = assetScanRecord.scanLongitude?.toFloatOrNull(),
            accuracy = assetScanRecord.accuracy?.toFloatOrNull(),
            mcn = assetScanRecord.mcn,
            coverageCd = assetScanRecord.coverageCd,
            createdAt = LocalDateTime.now(),
            createdBy = modifiedBy
        )
        assetScanDataCache.add(scanData)
    }

    private fun flushAssetScanData(){
        val scanDataList = assetScanDataRepository.saveAll(assetScanDataCache)
        scanDataMap.putAll(scanDataList.associateBy { it.taskNbr + "_" + it.srNbr })
        assetScanDataCache.clear()
    }

    private fun updateExecutionStats(fileId: String, successCount: Int, failedCount: Int, startTimeStamp: LocalDateTime){
        fileUploadLogRepository.updateProgressStatus(
            fileId = fileId,
            progressStatus = FileUploadStatus.InProgress,
            successCount = successCount,
            failedCount = failedCount,
            executionTime = Duration.between(startTimeStamp, LocalDateTime.now()).toMillis()
        )
        logger.info("${successCount + failedCount} Record processed successCount: $successCount failedCount: $failedCount")
    }

    private fun flushExecutionSummary(executionResults: List<ExecutionResult?>, csvPrinter: CSVPrinter){
        executionResults.forEach { executionResult ->
            csvPrinter.printRecord(
                *executionResult!!.csvRecord.map { CsvUtils.escapeAndSanitizeCsvField(it) }.toList().toTypedArray(),
                CsvUtils.escapeAndSanitizeCsvField(executionResult.executionStatus.value),
                CsvUtils.escapeAndSanitizeCsvField(executionResult.executionSummary.toString())
            )
        }
        csvPrinter.flush()
    }


    class AssetWrapper(
        val asset: Asset,
        val taskNbr: String,
        val srNbr: String,
        val appendSrRef: Boolean = false,
        val nullifySrRef: Boolean = false,
        val locationHistoryUpdate: Boolean = false
    )
}