package com.r3.ncr.api.service.import.geotag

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
import com.r3.ncr.api.repository.EntitlementRepository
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
import com.r3.ncr.api.model.enum.ServiceStatus
import org.apache.commons.csv.CSVFormat
import org.apache.commons.csv.CSVParser
import org.apache.commons.csv.CSVPrinter
import org.apache.commons.csv.CSVRecord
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
import java.util.concurrent.ExecutorService
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.ThreadPoolExecutor
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger

@Component
class AssetGeotagScanBulkImporterV2(
    private val assetAuditService: AssetAuditService,
    private val fileUploadLogRepository: FileUploadLogRepository,
    private val assetRepository: AssetRepository,
    private val assetScanDataRepository: AssetScanDataRepository,
    private val entitlementRepository: EntitlementRepository,
    private val siteRepository: SiteRepository,
    private val cachingService: CachingService,
    private val assetService: AssetService,
    @Value("\${asset-geo-tag-shard-count}") private val shardCount: Int
): AssetGeotagScanBulkImporterBase() {
    private val logger: Logger = LoggerFactory.getLogger(this::class.java)

    @Value("\${uploads-dir}")
    private val uploadDir = "uploads"

    @Value("\${valid-address-radius}")
    private val validAddressRadius: String = "0.3"

    @Value("\${asset-geo-tag-batch-size}")
    private val batchSize: Int = 200

    private val excludedFromAuditStatuses = setOf(
        GeoTagScanProcessingStatus.GeotagVerifiedSite,
        GeoTagScanProcessingStatus.SiteGeoTagMissing,
        GeoTagScanProcessingStatus.TaskGeoTagMissing
    )

    private val SHARD_QUEUE_CAPACITY = 50

    init {
        require(shardCount > 0) {
            "asset-geo-tag-shard-count must be a positive integer, got $shardCount. Check your application.yml."
        }
    }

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
            var executionStats: ExecutionStats? = null

            importFile.bufferedReader().use { inBufferedReader ->
                summaryFile.bufferedWriter().use { outBufferedWriter ->
                    prepareSummaryHeader(inBufferedReader, outBufferedWriter, 1)

                    CSVParser(
                        inBufferedReader,
                        CSVFormat.Builder.create().setHeader(AssetGeoTagScanHeader::class.java).build()
                    ).use { csvParser ->
                        CSVPrinter(outBufferedWriter, CSVFormat.Builder.create().build()).use { csvPrinter ->
                            executionStats = processImport(csvParser, csvPrinter, fileId, modifiedBy, startTimeStamp)
                        }
                    }
                }
            }

            val stats = executionStats
            return if (stats == null) {
                null
            } else {
                ImportExecutionResponse(
                    status = FileUploadStatus.Completed,
                    successCount = stats.successCount,
                    failedCount = stats.failedCount,
                    startTimestamp = startTimeStamp,
                    executionTime = Duration.between(startTimeStamp, LocalDateTime.now()).toMillis(),
                    description = FileUploadStatus.Completed.name
                )
            }
        } catch (e: Exception) {
            logger.error("Error while processing Geo Tag import file: ${e.formatMessage()} ")
            return null
        }
    }

    private fun processImport(
        csvParser: CSVParser, csvPrinter: CSVPrinter, fileId: String, modifiedBy: String, startTimeStamp: LocalDateTime
    ): ExecutionStats? {
        val successCount = AtomicInteger()
        val failedCount = AtomicInteger()
        val shards = List(shardCount) {
            ShardWorker(assetRepository, assetScanDataRepository, entitlementRepository, siteRepository, cachingService, assetService, validAddressRadius.toDouble())
        }
        val executors = List(shardCount) { index -> singleThreadBounded(index) }
        val pendingBatches = Array(shardCount) { mutableListOf<BatchRecord?>() }
        val pendingResults = Array(shardCount) { mutableListOf<ExecutionResult?>() }

        fun submitBatch(shardIndex: Int) {
            val batchSnapshot = pendingBatches[shardIndex]
            val resultsSnapshot = pendingResults[shardIndex]
            pendingBatches[shardIndex] = mutableListOf()
            pendingResults[shardIndex] = mutableListOf()

            executors[shardIndex].execute {
                try {
                    val (localSuccess, localFailed) = shards[shardIndex].processBatch(batchSnapshot, resultsSnapshot, modifiedBy)
                    val totalSuccess = successCount.addAndGet(localSuccess)
                    val totalFailed = failedCount.addAndGet(localFailed)
                    synchronized(csvPrinter) {
                        shards[shardIndex].flushExecutionSummary(resultsSnapshot, csvPrinter)
                    }
                    updateExecutionStats(fileId, totalSuccess, totalFailed, startTimeStamp)
                } catch (e: Exception) {
                    logger.error("Shard $shardIndex batch failed: ${e.formatMessage()}")

                    batchSnapshot.forEachIndexed { idx, batchRecord ->
                        if (resultsSnapshot[idx] == null) {
                            resultsSnapshot[idx] = ExecutionResult(
                                ExecutionStatus.FAILED,
                                StringBuilder("Batch processing error: ${e.message}"),
                                batchRecord!!.csvRecord
                            )
                        }
                    }

                    var batchSuccess = 0
                    var batchFailed = 0
                    resultsSnapshot.forEach { result ->
                        if (result?.executionStatus == ExecutionStatus.SUCCESS) batchSuccess++ else batchFailed++
                    }
                    val totalSuccess = successCount.addAndGet(batchSuccess)
                    val totalFailed = failedCount.addAndGet(batchFailed)

                    synchronized(csvPrinter) {
                        try {
                            shards[shardIndex].flushExecutionSummary(resultsSnapshot, csvPrinter)
                        } catch (csvEx: Exception) {
                            logger.error("Failed to write error summary to CSV after batch failure: ${csvEx.formatMessage()}")
                        }
                    }
                    updateExecutionStats(fileId, totalSuccess, totalFailed, startTimeStamp)
                }
            }
        }

        try {
            for (csvRecord in csvParser) {
                if (isResetRequested) {
                    assetAuditService.waitForFlushAssets()
                    return null
                }

                val shardIndex = shardIndexFor(csvRecord)
                try {
                    val assetScanRecord = createAssetScanRecord(csvRecord)
                    validateRecord(assetScanRecord)
                    pendingBatches[shardIndex].add(BatchRecord(csvRecord, assetScanRecord))
                    pendingResults[shardIndex].add(null)
                } catch (e: Exception) {
                    pendingBatches[shardIndex].add(null)
                    pendingResults[shardIndex].add(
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

                if (pendingBatches[shardIndex].size == batchSize) {
                    submitBatch(shardIndex)
                }
            }

            pendingBatches.indices.forEach { shardIndex ->
                if (pendingBatches[shardIndex].isNotEmpty()) submitBatch(shardIndex)
            }
        } finally {
            executors.forEach { it.shutdown() }
            var interrupted = false
            executors.forEach { executor ->
                try {
                    if (!executor.awaitTermination(300, TimeUnit.SECONDS)) {
                        logger.warn("Executor did not terminate within 300s; forcing shutdown")
                        executor.shutdownNow()
                    }
                } catch (ie: InterruptedException) {
                    interrupted = true
                    executor.shutdownNow()
                }
            }
            if (interrupted) Thread.currentThread().interrupt()
        }

        return ExecutionStats(successCount.get(), failedCount.get(), startTimeStamp)
    }

    /** Routes a record by asset identity so every scan for the same asset lands on the same shard, in order. */
    private fun shardIndexFor(csvRecord: CSVRecord): Int {
        val key = csvRecord.get(AssetGeoTagScanHeader.AssetSerialNbr) + "-" + csvRecord.get(AssetGeoTagScanHeader.AssetProductId)
        return (key.hashCode() and Int.MAX_VALUE) % shardCount
    }

    private fun singleThreadBounded(index: Int): ExecutorService =
        ThreadPoolExecutor(
            1, 1, 0L, TimeUnit.MILLISECONDS,
            LinkedBlockingQueue(SHARD_QUEUE_CAPACITY),
            { r -> Thread(r, "geotag-shard-$index") }
        ) { r, executor ->
            if (!executor.isShutdown) {
                try {
                    executor.queue.put(r)
                } catch (ie: InterruptedException) {
                    Thread.currentThread().interrupt()
                    logger.warn("Interrupted while enqueuing task for shard executor; task dropped")
                }
            }
        }

    private fun updateExecutionStats(fileId: String, successCount: Int, failedCount: Int, startTimeStamp: LocalDateTime) {
        fileUploadLogRepository.updateProgressStatus(
            fileId = fileId,
            progressStatus = FileUploadStatus.InProgress,
            successCount = successCount,
            failedCount = failedCount,
            executionTime = Duration.between(startTimeStamp, LocalDateTime.now()).toMillis()
        )
        logger.info("${successCount + failedCount} Record processed successCount: $successCount failedCount: $failedCount")
    }

    private inner class ShardWorker(
        private val assetRepository: AssetRepository,
        private val assetScanDataRepository: AssetScanDataRepository,
        private val entitlementRepository: EntitlementRepository,
        private val siteRepository: SiteRepository,
        private val cachingService: CachingService,
        private val assetService: AssetService,
        private val validAddressRadius: Double
    ) {
        private val logger: Logger = LoggerFactory.getLogger(this::class.java)

        private var assetCache = mutableMapOf<String, Asset>()
        private val assetScanDataCache = mutableListOf<AssetScanData>()
        private val assetBatch = mutableMapOf<String, List<AssetWrapper>>()
        private val allAssetBatch = mutableListOf<Pair<String, LocalDate>>()
        private val scanDataMap = mutableMapOf<String, AssetScanData>()
        private val activeEntitlementAssetIds = mutableSetOf<String>()

        fun processBatch(
            batchRecords: List<BatchRecord?>, executionResultBuffer: MutableList<ExecutionResult?>, modifiedBy: String
        ): Pair<Int, Int> {
            var ledgerUpdated = false
            try {
                loadBatchData(batchRecords)
                var successCount = 0
                var failedCount = 0

                batchRecords.forEachIndexed { index, batchRecord ->
                    try {
                        if (batchRecord == null) failedCount++
                        else {
                            processRecord(batchRecord, modifiedBy, index, executionResultBuffer)
                            successCount++
                        }
                    } catch (ge: GeoTagMissingException) {
                        successCount++
                        executionResultBuffer[index] = ExecutionResult(
                            ExecutionStatus.SUCCESS,
                            StringBuilder("Warning: " + ge.message + " # " + (ge.cause?.let { it.toString() + (it.cause ?: "") } ?: "")),
                            batchRecord!!.csvRecord
                        )
                        logger.info("Record processed with error: Cause: " + ge.formatMessage())
                    } catch (e: Exception) {
                        failedCount++
                        executionResultBuffer[index] = ExecutionResult(
                            ExecutionStatus.FAILED,
                            StringBuilder("Cause: " + e.message + (e.cause?.let { " # " + it.toString() + (it.cause ?: "") } ?: "")),
                            batchRecord!!.csvRecord
                        )
                        logger.info("Record Validation Failed: Cause: " + e.formatMessage())
                    }
                }

                flushAssetScanData()
                updateLedger()
                ledgerUpdated = true
                updateScannedTimeStamps()
                return successCount to failedCount
            } finally {
                if (!ledgerUpdated) {
                    // Corda call did not complete: AssetScanData was saved to DB but the ledger is out of sync. Re-mark any SUCCESS entries so the CSV reflects reality.
                    executionResultBuffer.forEachIndexed { idx, result ->
                        if (result?.executionStatus == ExecutionStatus.SUCCESS) {
                            executionResultBuffer[idx] = ExecutionResult(
                                ExecutionStatus.FAILED,
                                StringBuilder(
                                    "Ledger update did not complete. AssetScanData was saved to DB " +
                                            "but Corda ledger was not updated. The record must be re-imported."
                                ),
                                result.csvRecord
                            )
                        }
                    }
                }
                assetBatch.clear()
                allAssetBatch.clear()
                scanDataMap.clear()
                assetScanDataCache.clear()
                activeEntitlementAssetIds.clear()
            }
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
            val tracker = mutableMapOf<String, Int>()
            val buckets = LinkedHashMap<Int, MutableList<AssetData>>()
            val assetByItemInstance = HashMap<String, Asset>()

            for (assetWrapperList in assetBatch.values) {
                for (assetWrapper in assetWrapperList) {
                    val itemInstance = requireNotNull(assetWrapper.asset.itemInstance) { "Asset(id=${assetWrapper.asset.id}) has null itemInstance; cannot update ledger for move" }
                    val index = tracker.getOrDefault(itemInstance, 0)

                    buckets.getOrPut(index) { mutableListOf() }.add(
                        assetWrapper.asset.toAssetData(
                            isServiceUpdate = false,
                            isContractUpdate = false,
                            srRef = scanDataMap[assetWrapper.taskNbr + "_" + assetWrapper.srNbr]?.id,
                            appendSrRef = assetWrapper.appendSrRef,
                            nullifySrRef = assetWrapper.nullifySrRef,
                            locationHistoryUpdate = assetWrapper.locationHistoryUpdate
                        )
                    )

                    tracker[itemInstance] = index + 1
                    assetByItemInstance[itemInstance] = assetWrapper.asset
                }
            }

            assetService.onLedgerAssetUpdateForMove(buckets.values.toList(), assetByItemInstance)
        }

        private fun loadBatchData(batchRecords: List<BatchRecord?>){
            val serialSet = batchRecords.mapNotNull { it?.assetScanRecord?.serialNbr }.toSet()
            val assets = assetRepository.findAllBySerialNbr(serialSet.toList())
            assetCache = assets.associateBy { it.serialNbr!! + "_" + (it.productId?:"") }.toMutableMap()

            val assetIds = assets.mapNotNull { it.id }.toSet()
            activeEntitlementAssetIds.clear()
            if (assetIds.isNotEmpty()) {
                activeEntitlementAssetIds.addAll(
                    entitlementRepository.findServicesByAssetIds(assetIds)
                        .filter { it.serviceStatus == ServiceStatus.ACTIVE }
                        .mapNotNull { it.assetId?.id }
                        .toSet()
                )
            }
        }

        private fun processRecord(
            batchRecord: BatchRecord, modifiedBy: String, index: Int, executionResultBuffer: MutableList<ExecutionResult?>
        ) {
            val scanTimeStamp = batchRecord.assetScanRecord.endDate!!
                .toLocalDateTime(arrayOf("dd/MM/yy", "dd/MM/yyyy", "dd-MMM-yy", "dd-MMM-yyyy"))
                .toLocalDate()
            val asset = assetCache[batchRecord.assetScanRecord.serialNbr + "_" + (batchRecord.assetScanRecord.pid ?: "")]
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
            val asset: Asset = assetBatch[assetId]?.lastOrNull()?.asset ?: assetRepository.findById(assetId).get()
            val scannedLatitude = assetScanRecord.scanLatitude!!
            val scannedLongitude = assetScanRecord.scanLongitude!!
            val taskNbr = assetScanRecord.taskNbr!!
            val srNbr = assetScanRecord.srNbr!!

            val processingStatus =
                if (asset.site != null && (asset.site!!.latitude.isNullOrBlank() || asset.site!!.longitude.isNullOrBlank())) {
                    logger.debug("Site Geotag Missing. Site Id: " + asset.site!!.ncrSiteId)
                    GeoTagScanProcessingStatus.SiteGeoTagMissing
                } else if (scannedLatitude.isBlank() || scannedLongitude.isBlank()) {
                    GeoTagScanProcessingStatus.TaskGeoTagMissing
                } else if (asset.site != null && isScanGeotagWithinPrescribedGeotag(
                        asset.site.latitude!!, asset.site.longitude!!, scannedLatitude, scannedLongitude, validAddressRadius
                    )
                ) {
                    logger.debug("Scan Within Range of the Asset's existing site")
                    if (asset.locationVerificationStatus == AssetLocationVerificationStatus.UnVerified
                        || asset.locationVerificationStatus == AssetLocationVerificationStatus.AutoMoveComplete
                        || asset.currentLocationScanCount == 1 || asset.newLocationScan
                    ) {
                        saveAssetScanData(assetScanRecord, modifiedBy)
                        assetBatch[asset.id!!] = (assetBatch[asset.id] ?: emptyList()) + AssetWrapper(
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
                    )
                    if (site != null) {
                        val status = if ((asset.currentLocationScanCount == 1 && asset.suggestedSite?.ncrSiteId == site.ncrSiteId)) {
                            handleConsecutiveMoveScan(asset, site, scanTimeStamp, assetScanRecord, modifiedBy)
                        } else {
                            handleFirstMoveScan(asset, site, scanTimeStamp, assetScanRecord, modifiedBy)
                        }
                        saveAssetScanData(assetScanRecord, modifiedBy)
                        status
                    } else {
                        validateUpdateNewScannedLocation(asset, scannedLatitude, scannedLongitude, taskNbr, srNbr)
                        GeoTagScanProcessingStatus.UnknownLocationScanned
                    }
                }

            val shouldExcludeFromAudit = processingStatus in excludedFromAuditStatuses && activeEntitlementAssetIds.contains(assetId)
            if (!shouldExcludeFromAudit) {
                allAssetBatch.add(assetId!! to scanTimeStamp)
            }

            return processingStatus
        }

        private fun handleFirstMoveScan(
            asset: Asset, site: Site, scanTimeStamp: LocalDate, assetScanRecord: AssetScanRecord, modifiedBy: String
        ): GeoTagScanProcessingStatus {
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
                taskNbr = taskNbr,
                srNbr = srNbr,
                locationHistoryUpdate = false
            )
            return GeoTagScanProcessingStatus.PotentialAutoMove
        }

        private fun handleConsecutiveMoveScan(
            asset: Asset, site: Site, scanTimeStamp: LocalDate, assetScanRecord: AssetScanRecord, modifiedBy: String
        ): GeoTagScanProcessingStatus {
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
                    previousSiteNbr = if (asset.prevIBSite != null) asset.prevIBSite.ncrSiteId else asset.site?.ncrSiteId,
                    previousCustomerNbr = asset.customer?.customerNbr,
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
            if (asset.scanLatitude.isNullOrBlank() || asset.scanLongitude.isNullOrBlank()) {
                assetRepository.updateScannedLatitudeLongitude(asset.id!!, scannedLatitude, scannedLongitude)
                updateAssetBatch(asset, scannedLatitude, scannedLongitude, false, taskNbr, srNbr)
            } else {
                val diffDistance = haversineDistance(
                    scannedLatitude.toDouble(),
                    scannedLongitude.toDouble(),
                    asset.scanLatitude.toDouble(),
                    asset.scanLongitude.toDouble()
                )
                if (diffDistance > validAddressRadius) {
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

        private fun updateAssetBatch(asset: Asset, scannedLatitude: String, scannedLongitude: String, newLocationScan: Boolean, taskNbr: String, srNbr: String) {
            if (asset.autoMoved && newLocationScan) {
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
            } else if (asset.currentLocationScanCount == 1) {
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
            } else {
                if (newLocationScan) {
                    assetBatch[asset.id!!] = (assetBatch[asset.id] ?: emptyList()) + AssetWrapper(
                        asset.copy(
                            scanLatitude = scannedLatitude,
                            scanLongitude = scannedLongitude,
                            newLocationScan = true
                        ),
                        taskNbr = taskNbr,
                        srNbr = srNbr,
                        nullifySrRef = true,
                        locationHistoryUpdate = false
                    )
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
                        !(currSite != null && ((it.addressLine1 != null && it.addressLine1.equals(currSite.addressLine1, ignoreCase = true)) ||
                                ((it.city != null && it.city.equals(currSite.city, ignoreCase = true)) &&
                                        (it.postalCode != null && it.postalCode.take(5).equals(currSite.postalCode?.take(5), ignoreCase = true)) &&
                                        (it.addressLine1 != null && it.addressLine1.take(4).equals(currSite.addressLine1?.take(4), ignoreCase = true)))
                                ))
            }
            if (scanCount == 1) {
                val siteRecord = filteredSites?.firstOrNull { it.siteNbr == currScanSite?.ncrSiteId }
                if (siteRecord != null) {
                    if (isScanGeotagWithinPrescribedGeotag(
                            siteRecord.latitude!!, siteRecord.longitude!!, scannedLatitude, scannedLongitude, validAddressRadius
                        )
                    ) {
                        return siteRepository.findByNcrSiteId(siteRecord.siteNbr)
                    }
                }
            }
            return filteredSites
                ?.firstOrNull { siteRecord ->
                    isScanGeotagWithinPrescribedGeotag(
                        siteRecord.latitude!!, siteRecord.longitude!!, scannedLatitude, scannedLongitude, validAddressRadius
                    )
                }?.let { siteRecord ->
                    siteRepository.findByNcrSiteId(siteRecord.siteNbr)
                }
        }

        private fun saveAssetScanData(assetScanRecord: AssetScanRecord, modifiedBy: String) {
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

        private fun flushAssetScanData() {
            val scanDataList = assetScanDataRepository.saveAll(assetScanDataCache)
            scanDataMap.putAll(scanDataList.associateBy { it.taskNbr + "_" + it.srNbr })
        }

        fun flushExecutionSummary(executionResults: List<ExecutionResult?>, csvPrinter: CSVPrinter) {
            executionResults.forEach { executionResult ->
                csvPrinter.printRecord(
                    *executionResult!!.csvRecord.map { CsvUtils.escapeAndSanitizeCsvField(it) }.toList().toTypedArray(),
                    CsvUtils.escapeAndSanitizeCsvField(executionResult.executionStatus.value),
                    CsvUtils.escapeAndSanitizeCsvField(executionResult.executionSummary.toString())
                )
            }
            csvPrinter.flush()
        }
    }
}