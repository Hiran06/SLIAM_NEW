package com.r3.ncr.api.service.import.cfs

import com.r3.ncr.api.dto.ImportExecutionResponse
import com.r3.ncr.api.enums.FileUploadStatus
import com.r3.ncr.api.exception.RecordValidationFailedException
import com.r3.ncr.api.extensions.enumValueOfOrNull
import com.r3.ncr.api.extensions.formatMessage
import com.r3.ncr.api.extensions.toLocalDateTime
import com.r3.ncr.api.model.Asset
import com.r3.ncr.api.model.AssetServicesRaw
import com.r3.ncr.api.model.Contract
import com.r3.ncr.api.model.ContractAssets
import com.r3.ncr.api.model.Entitlement
import com.r3.ncr.api.model.enum.AccountSiteStatus
import com.r3.ncr.api.model.enum.ServiceStatus
import com.r3.ncr.api.repository.*
import com.r3.ncr.api.service.ContractService
import com.r3.ncr.api.service.import.data.ContractRecord
import com.r3.ncr.api.service.import.data.toAssetServicesRawModel
import com.r3.ncr.api.service.import.data.toModel
import com.r3.ncr.api.service.support.CachingService
import com.r3.ncr.api.utils.CsvUtils
import com.r3.ncr.cordapp.states.asset.AssetServiceStatus
import com.r3.ncr.cordapp.states.asset.IBStatus
import com.r3.ncr.cordapp.states.contract.ContractStatus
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
import java.time.LocalDateTime
import java.util.UUID
import kotlin.collections.MutableMap

@Component
open class McnExtractBulkImporterV2(
    private val fileUploadLogRepository: FileUploadLogRepository,
    private val contractService: ContractService,
    private val contractRepository: ContractRepository,
    private val customerRepository: CustomerRepository,
    private val contractAssetsRepository: ContractAssetsRepository,
    private val assetRepository: AssetRepository,
    private val assetServicesRawRepository: AssetServicesRawRepository,
    private val cachingService: CachingService,
    private val coverageRepository: ServiceCoverageRepository,
    private val suggestedEntitlementRepository: SuggestedEntitlementRepository
): MCNExtractBulkImporterBase() {
    private val logger: Logger = LoggerFactory.getLogger(this::class.java)

    @Value("\${uploads-dir}")
    private val uploadDir = "uploads"
    private val BATCH_SIZE = 1000
    private var contract: Contract? = null
    private var coverageSet = mutableSetOf<String>()
    private val assetsProcessed: MutableSet<String> = mutableSetOf()

    private val servicesRawCache = mutableMapOf<String?, List<AssetServicesRaw>>()
    private var servicesRawBySublineCache = mutableMapOf<String?, AssetServicesRaw>()
    private var assetCache = mutableMapOf<String?, Asset?>()
    private val customerSiteCache = mutableMapOf<String, MutableMap<String, AccountSiteStatus?>?>()

    private val executionResultBuffer = mutableListOf<ExecutionResult?>()
    private var servicesRawBuffer = mutableSetOf<AssetServicesRaw>()
    private val sublineBuffer = mutableSetOf<String>()

    private val itemInstancesToProcess = mutableSetOf<String>()
    private val contractAssets = mutableSetOf<ContractAssets>()
    private val contractEntitlements = mutableSetOf<Entitlement>()
    private val assetEntitlementsMap = mutableMapOf<String, MutableSet<Entitlement>>()
    private var isIncrementalLoad = false

    override fun processImportFile(
        modifiedBy: String, importFile: File, summaryFile: File, fileId: String, isFullUpload: Boolean
    ): ImportExecutionResponse? {
        validateImportFileLocation(uploadDir, importFile)

        val startTimeStamp = LocalDateTime.now()
        var successCount = -1
        var failedCount = -1
        var isReset = false
        cleanUp()

        coverageSet = coverageRepository.findAll().map { it.coverage }.toMutableSet()
        isIncrementalLoad = assetServicesRawRepository.count() > 0

        importFile.bufferedReader().use { inBufferedReader ->
            summaryFile.bufferedWriter().use { outBufferedWriter ->
                prepareSummaryHeader(inBufferedReader, outBufferedWriter, 1) //To Skip Source Headers & write

                CSVParser(
                    inBufferedReader, CSVFormat.Builder.create().setHeader(MCNHeaders::class.java).build()
                ).use { csvParser ->
                    CSVPrinter(outBufferedWriter, CSVFormat.Builder.create().build()).use { csvPrinter ->
                        val executionStats = processImport(csvParser, csvPrinter, fileId, modifiedBy, startTimeStamp)
                        if(executionStats == null) isReset = true
                        else{
                            successCount = executionStats.successCount
                            failedCount = executionStats.failedCount
                        }
                    }
                }
            }
        }

        cleanUp()
        return if(isReset){
            null
        }
        else {
            ImportExecutionResponse(
                status = FileUploadStatus.Completed,
                successCount = successCount,
                failedCount = failedCount,
                startTimestamp = startTimeStamp,
                executionTime = Duration.between(startTimeStamp, LocalDateTime.now()).toMillis(),
                description = FileUploadStatus.Completed.name
            )
        }
    }

    private fun cleanUp(){
        servicesRawCache.clear()
        servicesRawBySublineCache.clear()
        assetCache.clear()
        contract = null

        contractEntitlements.clear()
        contractAssets.clear()
        assetEntitlementsMap.clear()

        executionResultBuffer.clear()
        sublineBuffer.clear()
        coverageSet.clear()
        customerSiteCache.clear()
        assetsProcessed.clear()
    }

    private fun processImport(
        csvParser: CSVParser, csvPrinter: CSVPrinter, fileId: String, modifiedBy: String, startTimeStamp: LocalDateTime
    ): ExecutionStats?{
        val batch = mutableListOf<BatchRecord?>()
        var prevContractIdentifier = ""
        var contractIdentifier = ""
        var executionStats = ExecutionStats(0, 0, startTimeStamp)

        for (csvRecord in csvParser) {
            if (isResetRequested) return null

            try {
                val contractRecord = createContractRecord(csvRecord)
                if(contractRecord.subLineSerialNbr == "30-51955857"){
                    logger.debug(contractRecord.subLineSerialNbr)
                }
                validateCSVRecord(contractRecord)

                contractIdentifier = "${contractRecord.contractNbr}-${contractRecord.contractModifier}"
                // Process if different contract is encountered
                if(prevContractIdentifier != "" && prevContractIdentifier != contractIdentifier){
                    executionStats = processBatch(batch, executionStats, prevContractIdentifier, fileId, modifiedBy, csvPrinter,true)
                }

                batch.add(BatchRecord(csvRecord, contractRecord))
                prevContractIdentifier = contractIdentifier
                executionResultBuffer.add(null)
            }catch (e: Exception){
                batch.add(null)
                executionResultBuffer.add(
                    ExecutionResult(
                        ExecutionStatus.FAILED,
                        StringBuilder("Cause: " + e.message + (e.cause?.let { " # " + it.toString() + (it.cause ?: "") }?: "")),
                        csvRecord
                    )
                )
                logger.info("CSV Record Validation failed: Cause: " + e.formatMessage())
            }

            if(batch.size == BATCH_SIZE){
                executionStats = processBatch(batch, executionStats, contractIdentifier, fileId, modifiedBy, csvPrinter, false)
            }
        }

        if(batch.isNotEmpty()){
            executionStats = processBatch(batch, executionStats, contractIdentifier, fileId, modifiedBy, csvPrinter, true)
        }
        return executionStats
    }

    private fun processBatch(
        batchRecords: MutableList<BatchRecord?>, executionStats: ExecutionStats, contractIdentifier: String,
        fileId: String, modifiedBy: String, csvPrinter: CSVPrinter, flushContract: Boolean = false
    ): ExecutionStats{
        loadBatchData(contractIdentifier, batchRecords)

        batchRecords.forEachIndexed { index, batchRecord ->
            try {
                if (batchRecord == null) executionStats.failedCount++
                else {
                    validateContractRecord(batchRecord.contractRecord)
                    processRecord(batchRecord, fileId, modifiedBy, index)
                    executionStats.successCount++
                }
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

        updateExecutionStats(fileId, executionStats.successCount, executionStats.failedCount, executionStats.startTimeStamp)
        flushExecutionSummary(executionResultBuffer, csvPrinter)
        executionResultBuffer.clear()
        batchRecords.clear()
        flushDbUpdates()

        if(flushContract){
            processContract()
        }

        return executionStats
    }

    private fun processContract(){
        if(contract == null) return
        logger.info("Start Persisting Contract: ${contract?.contractModifier}-${contract?.contractNbr}")

        val updatedContractAssets = mutableSetOf<ContractAssets>()
        val existingContractAssets = contractAssetsRepository.findContractAssetsByContractId(contract!!.id!!).toMutableSet()
        val assetIdItemInstanceMap = contractAssets.associateBy({it.assetId}, {it.itemInstanceNbr})
        logger.info("Populate Contract Assets")
        // Add existing contract assets and any new contract assets fetched from input csv
        if(existingContractAssets.isNotEmpty()){
            existingContractAssets.forEach {
                if(assetIdItemInstanceMap.containsKey(it.assetId)){
                    updatedContractAssets.add(it.copy(itemInstanceNbr = assetIdItemInstanceMap[it.assetId]))
                }else{
                    val a = assetRepository.getReferenceById(it.assetId!!)
                    updatedContractAssets.add(it.copy(itemInstanceNbr = a.itemInstance))
                }
            }

            contractAssets.forEach { ca->
                var found = false;
                existingContractAssets.forEach { eca ->
                    if(eca.assetId == ca.assetId){
                        found = true;
                    }
                }
                if(!found){
                    updatedContractAssets.add(ca)
                }
            }
        }else{
            updatedContractAssets.addAll(contractAssets)
        }


        logger.info("Populate Contract Entitlements")
        contract!!.entitlements.forEach{ ce ->
            if(!contractEntitlements.contains(ce)){
                contractEntitlements.add(ce)
            }
        }

        logger.info("Populate Asset Entitlements")
        val skippedItemInstances = assetEntitlementsMap.keys - itemInstancesToProcess
        skippedItemInstances.forEach { assetEntitlementsMap.remove(it) }
        assetEntitlementsMap.keys.forEach{ itemInstance ->
            val asset = assetRepository.findByItemInstance(itemInstance)!!
            val updated = assetEntitlementsMap[itemInstance]?: mutableSetOf()
            asset.entitlements.forEach{ entitlement ->
                if(!updated.contains(entitlement)){
                    updated.add(entitlement)
                }
            }
        }

        contractService.onLedgerContractCreateUpdate(
            listOf(contract!!.copy(
                entitlements = contractEntitlements, assets = updatedContractAssets
            )), assetEntitlementsMap
        )

        val activeItemInstances = assetEntitlementsMap.filter {
            val activeServices =
                it.value.count { service -> service.serviceStatus == ServiceStatus.ACTIVE }
            activeServices > 0
        }.keys

        val itemInstanceToProcess = itemInstancesToProcess.intersect(activeItemInstances)

        if(itemInstanceToProcess.isNotEmpty()) {
            if(isIncrementalLoad){
                val serviceNumbers = contractEntitlements.mapNotNull { it.serviceNbr }.toSet()
                val assetIds = suggestedEntitlementRepository.findAssetWithAddSuggestion(serviceNumbers).mapNotNull { it.assetId }
                assetRepository.markScanProcessRequire(assetIds)
            }
            assetRepository.markScanProcessRequireByItemInstance(itemInstanceToProcess.toList())
        }

        //clean-up all the In-memory Details related to previous Contract
        contractAssets.clear()
        assetEntitlementsMap.clear()
        contractEntitlements.clear()
        itemInstancesToProcess.clear()
    }

    private fun loadBatchData(contractIdentifier: String, batchRecords: MutableList<BatchRecord?>){
        val services = servicesRawCache[contractIdentifier]
        val contractNbr = contractIdentifier.split("-")[0]
        val contractModifier = contractIdentifier.split("-")[1]

        if(services.isNullOrEmpty()){
            val servicesRaw = assetServicesRawRepository.findByContractNbrAndContractModifier(
                contractNbr, contractModifier
            )
            servicesRawCache[contractIdentifier] = servicesRaw
            servicesRawBySublineCache = servicesRaw.associateBy { it.sublineNbr }.toMutableMap()
        }
        val itemInstances = batchRecords.mapNotNull{ it?.contractRecord?.subLineItemInstanceNbr }.toSet()
        assetCache = assetRepository.findAssetsByItemInstances(itemInstances.toList()).associateBy { it.itemInstance }.toMutableMap()
    }

    private fun validateContractRecord(contractRecord: ContractRecord){
        val errorMessage = StringBuilder()
        try{
            val customerSiteCacheRecord = if(customerSiteCache.containsKey(contractRecord.customerNbr!!)){
                customerSiteCache[contractRecord.customerNbr]
            }else{
                populateCustomerSiteCache(contractRecord.customerNbr)
                customerSiteCache[contractRecord.customerNbr]
            }
            if (customerSiteCacheRecord == null) {
                errorMessage.append(" # CustomerNbr doesn't exist. Try creating Customer first.")
            } else {
                if (contractRecord.customerNbr.isNotBlank() && !isServiceExpiredOrTerminated(contractRecord.subLineStatus!!)) {
                    if (!customerSiteCacheRecord.containsKey(contractRecord.subLineInstalledSiteNbr)) {
                        errorMessage.append(" # SubLine Installed SiteNbr (${contractRecord.subLineInstalledSiteNbr}) doesn't exist. Try creating Site first.")
                    } else if (customerSiteCacheRecord[contractRecord.subLineInstalledSiteNbr] == AccountSiteStatus.I && !isExistingCFSLine(contractRecord)) {
                        errorMessage.append(" # SubLine Installed SiteNbr (${contractRecord.subLineInstalledSiteNbr}) is Inactive.")
                    }
                }
            }
        } catch (e: Exception) {
            throw RecordValidationFailedException(" # Record validation failed. " + errorMessage + e.formatMessage())
        }

        if (errorMessage.isNotBlank()) {
            throw RecordValidationFailedException(errorMessage.toString())
        }
    }

    private fun populateCustomerSiteCache(customerNbr: String){
        val customerSiteCacheList = customerRepository.findCustomerWithSites(customerNbr)
        customerSiteCache[customerNbr] = if(customerSiteCacheList.isNullOrEmpty()){
            null
        }else{
            val siteCacheMap = mutableMapOf<String, AccountSiteStatus?>()
            customerSiteCacheList.forEach {
                siteCacheMap[it.getNcrSiteId()] = it.getAccountSiteStatusCd()
            }
            siteCacheMap
        }
    }

    private fun isExistingCFSLine(contractRecord: ContractRecord): Boolean{
        return servicesRawBySublineCache[contractRecord.subLineNbr!!] != null || sublineBuffer.contains(contractRecord.subLineNbr)
    }

    private fun processRecord(batchRecord: BatchRecord, fileId: String, modifiedBy: String, index: Int){
        contract = getContract(batchRecord.contractRecord, fileId, modifiedBy)
        val executionSummary = StringBuilder()
        val contractRecord = batchRecord.contractRecord

        if ((!contractRecord.coverageCode.isNullOrBlank()) && (!coverageSet.contains(contractRecord.coverageCode))) {
            executionSummary.append("Warning: Coverage Code ${contractRecord.coverageCode} does not exist. ")
        }

        var isNewLine = false
        if (isExistingCFSLine(contractRecord)) {
            val changes = getChanges(contractRecord, servicesRawBySublineCache[contractRecord.subLineNbr]!!)
            if (changes.first) {
                executionSummary.append(changes.second)
            } else {
                executionSummary.append("Duplicate Record")
                executionResultBuffer[index] =
                    ExecutionResult(ExecutionStatus.SKIPPED, executionSummary, batchRecord.csvRecord)
                return
            }
        } else {
            isNewLine = true
        }

        val asset = findAsset(contractRecord, isNewLine)
        itemInstancesToProcess.add(asset.itemInstance!!)

        if (asset.site?.ncrSiteId != contractRecord.subLineInstalledSiteNbr) {
            executionSummary.append(" Info: Asset[${contractRecord.subLineItemInstanceNbr}]] existing InstalledSite(${asset.site?.ncrSiteId}) differs ${contractRecord.subLineInstalledSiteNbr}")
        }

        val entitlementStatus = determineServiceStatus(
            contractRecord.subLineStatus!!,
            contractRecord.subLineStartDate,
            contractRecord.subLineEndDate!!
        )
        if (entitlementStatus == ServiceStatus.ACTIVE || !isNewLine) {
            saveRawData(contractRecord, contract!!.status, entitlementStatus)
            populateMaps(contractRecord, entitlementStatus, modifiedBy, asset, fileId)
        }

        val executionStatus = if (isNewLine) ExecutionStatus.INSERTED else ExecutionStatus.UPDATE
        executionResultBuffer[index] = ExecutionResult(executionStatus, executionSummary, batchRecord.csvRecord)
    }

    private fun populateMaps(contractRecord: ContractRecord, entitlementStatus: ServiceStatus, modifiedBy: String, asset: Asset, fileId: String){
        val entitlement  = createEntitlement(contractRecord, entitlementStatus, modifiedBy)
        val entitlements = if (assetsProcessed.contains(asset.id)) {
            assetEntitlementsMap[contractRecord.subLineItemInstanceNbr]
                ?: asset.entitlements
        } else {
            assetsProcessed.add(asset.id!!)
            mutableSetOf()
        }

        val existing = entitlements.filter {
            it.serviceNbr == entitlement.serviceNbr
        }
        if (existing.isNotEmpty()) {
            entitlements.remove(existing.first())
        }
        entitlements.add(entitlement)
        assetEntitlementsMap[asset.itemInstance!!] = entitlements


        contractEntitlements.add(entitlement)
        contractAssets.add(
            ContractAssets(
                assetId = asset.id,
                itemInstanceNbr = asset.itemInstance,
                status = enumValueOfOrNull(
                    entitlementStatus.name,
                    AssetServiceStatus.OTHER
                ),
                endDate = contractRecord.subLineEndDate?.toLocalDateTime()
                    ?.toLocalDate(),
                fileId = fileId,
                recent = true,
                isactive = true
            )
        )
    }

    private fun findAsset(
        contractRecord: ContractRecord, isNewLine: Boolean
    ): Asset {
        val asset = assetCache[contractRecord.subLineItemInstanceNbr!!]
        if(asset == null || (asset.ibStatus == IBStatus.D && isNewLine)){
            throw DataIntegrityViolationException("Could not find Asset: Instance Nbr[${contractRecord.subLineItemInstanceNbr}].")
        }
        return asset
    }

    private fun getContract(contractRecord: ContractRecord, fileId: String, modifiedBy: String) : Contract{
        if(contract?.contractNbr == contractRecord.contractNbr && contract?.contractModifier == contractRecord.contractModifier)
            return contract!!

        val customer = customerRepository.findByCustomerNbr(contractRecord.customerNbr!!)
            ?: throw DataIntegrityViolationException("Customer ${contractRecord.customerNbr} either deleted or doesn't exists")

        val uploadedContractStatus = determineContractStatus(contractRecord.contractStatus!!)
        return contractRepository.findByContractNbrAndContractModifier(
            contractRecord.contractNbr!!, contractRecord.contractModifier!!
        )?.copy(
            status = uploadedContractStatus,
            fileId = fileId,
            recent = true,
            updatedBy = modifiedBy,
            updatedAt = LocalDateTime.now()
        ) ?: contractRecord.toModel(
            id = UUID.randomUUID().toString(),
            status = uploadedContractStatus,
            createdBy = modifiedBy,
            customer = customer,
            fileId = fileId
        )
    }

    private fun saveRawData(contractRecord: ContractRecord, contractStatus: ContractStatus, entitlementStatus: ServiceStatus){
        val assetClassServiceMap = contractRecord.customerNbr?.let { cachingService.getCustomerAssetClassServiceCache(it) }
        val assetClassServiceData = assetClassServiceMap?.get("${contractRecord.subLineProductId?.substring(0, 4)}_${contractRecord.serviceNbr}")

        val quoteNbr = if (contractRecord.subLineServiceOrderId == "10001-1") {
            assetClassServiceData?.quoteNbr
        } else {
            contractRecord.subLineServiceOrderId
        }

        val assetServicesData = servicesRawBySublineCache[contractRecord.subLineNbr!!]
        val assetServicesRawData = if (assetServicesData != null) {
            contractRecord.toAssetServicesRawModel(assetServicesData.id, assetServicesData.createdAt, quoteNbr, serviceStatus = entitlementStatus,
                isProcessed = true, annualRate = contractRecord.annualRate, contractStatus = contractStatus, sublineStatus = entitlementStatus)
        } else {
            contractRecord.toAssetServicesRawModel(id = null, quoteNbr = quoteNbr, serviceStatus = entitlementStatus,
                isProcessed = true, annualRate = contractRecord.annualRate, contractStatus = contractStatus, sublineStatus = entitlementStatus)
        }
        servicesRawBuffer.add(assetServicesRawData)
        servicesRawBySublineCache[assetServicesRawData.sublineNbr] = assetServicesRawData
        sublineBuffer.add(assetServicesRawData.sublineNbr!!)
    }

    private fun flushDbUpdates(){
        assetRepository.resetAutoUpdated(itemInstancesToProcess.toList())
        assetServicesRawRepository.saveAll(servicesRawBuffer)
        assetServicesRawRepository.flush()

        servicesRawBuffer.clear()
        sublineBuffer.clear()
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

}