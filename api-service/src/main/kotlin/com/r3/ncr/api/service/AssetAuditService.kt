package com.r3.ncr.api.service

import com.r3.ncr.api.client.dto.AssetDataWrapper
import com.r3.ncr.api.config.SYSTEM_USER
import com.r3.ncr.api.dto.*
import com.r3.ncr.api.enums.FileImpexAction
import com.r3.ncr.api.enums.FileType
import com.r3.ncr.api.enums.FileUploadStatus
import com.r3.ncr.api.exception.GeoTagMissingException
import com.r3.ncr.api.extensions.*
import com.r3.ncr.api.model.*
import com.r3.ncr.api.model.enum.AccountSiteStatus
import com.r3.ncr.api.model.enum.MandatoryAssetAttribute
import com.r3.ncr.api.model.enum.RecommendedEntitlementAction
import com.r3.ncr.api.repository.*
import com.r3.ncr.api.service.support.CachingService
import com.r3.ncr.cordapp.states.ServiceCategory
import com.r3.ncr.cordapp.states.asset.AssetLocationVerificationStatus
import com.r3.ncr.cordapp.states.asset.AssetServiceStatus
import com.r3.ncr.cordapp.states.contract.ContractStatus
import org.slf4j.Logger
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Value
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor
import org.springframework.stereotype.Service
import java.lang.NumberFormatException
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.util.*
import java.util.concurrent.Future
import java.util.concurrent.TimeUnit
import java.util.concurrent.locks.ReentrantLock
import kotlin.math.*

interface AssetAuditService {
    fun auditAssets(): List<String>
    fun performScannedLocationAudit(
        assetId: String, scannedLatitude: String, scannedLongitude: String, modifiedBy: String, scanTimeStamp: LocalDate
    ): GeoTagScanProcessingStatus?

    fun flushAssets ()
    fun assetsFlushed(): Boolean

    fun haversineDistance(sourceLat: Double, sourceLong: Double, destLat: Double, destLong: Double): Double

    fun waitForFlushAssets()

    fun terminateAutomation();

}

enum class GeoTagScanProcessingStatus {
    SiteGeoTagMissing, GeotagVerifiedSite, AutoMoved, UnknownLocationScanned, TaskGeoTagMissing
}

@Service
class AssetAuditServiceImpl(
    private val contractService: ContractService,
    private val contractAssetsRepository: ContractAssetsRepository,
    private val assetRepository: AssetRepository,
    private val siteRepository: SiteRepository,
    private val contractRepository: ContractRepository,
    private val entitlementRepository: EntitlementRepository,
    private val cachingService: CachingService,
    private val assetService: AssetService,
    private val fileUploadLogService: FileUploadLogService,
    private val fileUploadLogRepository: FileUploadLogRepository,
    private val serviceTypeRepository: ServiceTypeRepository,
    private val threadPoolTaskExecutor: ThreadPoolTaskExecutor,
    @Value("\${valid-address-radius}") val validAddressRadius: String,
    @Value("\${asset-flow-batch-count}") val assetFlowBatchCount: Int,
    private val suggestedEntitlementRepository: SuggestedEntitlementRepository,
    private val automationRuleHelperService: AutomationRuleHelperService
) : AssetAuditService {
    val logger: Logger = LoggerFactory.getLogger(this::class.java)
    private var auditingLock: ReentrantLock = ReentrantLock()
    private var isResetRequested = false

    private val assetMap: MutableMap<String, AssetDataWrapper> = mutableMapOf()
    private val flushAssetsMap: MutableMap<String, AssetDataWrapper> = mutableMapOf()
    private val contractMap: MutableMap<String, ContractDto> = mutableMapOf()
    private val customerServicesMap: MutableMap<String, Boolean> = mutableMapOf()

    @Value("\${asset_scanned_in_the_last_number_of_days:60}")
    private val assetScannedIntheLastNdays: Long = 60

    @Value("\${asset_audit_service_use_on_ledger_asset_query:false}")
    private val useOnledgerAssetQueryCall: Boolean = false
    private var assetsFlushed = false
    private val assetsFlushFutures = mutableListOf<Future<*>>()
    private val slmServices = mutableListOf<String>()


    /**
     * Scheduled Job to Audit the Asset for cases such as missing data, geocode mismatch, entitlements mismatch
     * frequency could be once in midnight
     */
//    @Scheduled(cron = "0 0 2 * * *")
    override fun auditAssets(): List<String> {
        val isLockAcquired = auditingLock.tryLock(1, TimeUnit.HOURS)
        logger.info("Audit asset Job acquired lock: $isLockAcquired")
        logger.info("Asset Scanned Number of days Configuration: $assetScannedIntheLastNdays")
        logger.info("Asset Audit Service Use On Ledger Asset Query: $useOnledgerAssetQueryCall")
        if (isLockAcquired) {
            prepareJobPrerequisite()
            try {
                val startTimeStamp = LocalDateTime.now()
                val scanProcessPendingAssetIds = mutableSetOf<String>()
                scanProcessPendingAssetIds.addAll(assetRepository.listAssetsPendingScanProcess())
                logger.debug ("Assets With Scan Process flag: $scanProcessPendingAssetIds")
                if (scanProcessPendingAssetIds.isNotEmpty()) {
                    val auditLogId = createAuditLogEntry(scanProcessPendingAssetIds.size, 0)
                    executeAssetsAutomationRule(scanProcessPendingAssetIds.toList(), auditLogId, startTimeStamp)
                    val durationTook = Duration.between(startTimeStamp, LocalDateTime.now()).toMillis()
                    logger.info("Job completed. took $durationTook ms")
                } else {
                    logger.info("No Assets to process")
                }
            } catch (e: Exception) {
                logger.error("Error while auditing assets", e)
            } finally {
                forceExitAuditQueue()
                auditingLock.unlock()
                cachingService.purgeAllCache()
                logger.info("Audit asset Job released the acquired lock. IsLocked: " + auditingLock.isLocked)
            }
        } else {
            logger.info("Another Thread already performing the Auditing Job for Asset")
        }
        return emptyList()
    }

    private fun prepareJobPrerequisite() {
        assetMap.clear()
        contractMap.clear()
        slmServices.clear()
        cachingService.purgeAllCache()
    }

    private fun executeAssetsAutomationRule(assetIds: List<String>, auditLogId: String, startTimeStamp: LocalDateTime) {
        logger.info("Asset processing by Automation Rule initiated. Asset count: ${assetIds.size}")
        customerServicesMap.clear()
        try {
            assetIds.forEachIndexed { i, assetId ->
                try {
                    auditAsset(assetId)
                    if(isResetRequested){
                        return
                    }
                } catch (e: Exception) {
                    logger.error("Failed to audit asset " + e.formatMessage())
                }

                if ((i + 1) % assetFlowBatchCount == 0) {
                    processOnLedgerAssetAndContractUpdate()
                    auditLogExecutionStats(
                        logId = auditLogId,
                        progressStatus = FileUploadStatus.InProgress,
                        startTimeStamp = startTimeStamp,
                        successCount = (i + 1)
                    )
                    logger.info("No's of asset processed till now by Automation Rule: ${i + 1}")
                }
            }
            if(isResetRequested){
                return
            }
            processOnLedgerAssetAndContractUpdate(forceContractFlow = true)
            auditLogExecutionStats(
                logId = auditLogId,
                progressStatus = FileUploadStatus.Completed,
                startTimeStamp = startTimeStamp,
                successCount = assetIds.size
            )
        } catch (e: Exception) {
            logger.error("Error while auditing assets", e)
        }
    }

    private fun processOnLedgerAssetAndContractUpdate(forceContractFlow: Boolean = false) {
        try {
            val startTimeStamp = LocalDateTime.now()
            if (assetMap.isNotEmpty()) {
                assetService.onLedgerAssetCreateUpdate(assetMap, false)
            }

            if (contractMap.isNotEmpty() && (forceContractFlow || contractMap.size >= 25)) {
                logger.info("No's of contract to process ${contractMap.size}")
                val contractToFlushList = mutableListOf<Contract>()
                contractMap.values.forEach { contractDto ->
                    val services = if(useOnledgerAssetQueryCall)
                        assetService.getConsolidatedServicesByAssetItemInstances(contractDto.assets.map { it.itemInstance!! })
                    else
                        entitlementRepository.findServiceNbrByAssetIds(contractDto.assets.map { it.id!! })

                    val updatedEntitlements = services.mapNotNull { serviceNbr ->
                        val e = entitlementRepository.findOneByContractAndServiceNbr(contractDto.id!!, serviceNbr)
                        if (e.isPresent) {
                            Entitlement(
                                serviceNbr = serviceNbr,
                                subLineNbr = e.get().subLineNbr,
                               // contractId = contractDto.id,
                                serviceCategory = e.get().serviceCategory
                            )
                        } else {
                            null
                        }
                    }.toMutableSet()

                    val updatedAssets = contractDto.assets.map { asset ->
                        ContractAssets(
                            contractId = contractDto.id,
                            assetId = asset.id,
                            itemInstanceNbr = asset.itemInstance,
                            endDate = asset.endDate,
                            status = asset.assetServiceStatus
                        )
                    }.toMutableSet()

                    val customerCache = cachingService.getCustomerCache(contractDto.customer!!.customerNbr!!)

                    contractToFlushList.add(
                        contractDto.toModel(
                        updatedBy = SYSTEM_USER, assets = updatedAssets
                    ).copy(
                        //entitlements = updatedEntitlements,
                        customer = Customer(id = customerCache!!.id, customerNbr = customerCache.customerNbr),
                        autoUpdated = true
                    ))
                }
                contractService.onLedgerContractCreateUpdate(
                    contractToFlushList
                )

                contractMap.clear()
                val executionTime = Duration.between(startTimeStamp, LocalDateTime.now()).toMillis()
                logger.debug("Contracts processed successfully, took $executionTime ms")
            }
        } catch (e: Exception) {
            logger.error("Asset Auditing failed for Asset[ItemInstanceNbr]: ${assetMap.keys}", e)
        }
        assetMap.clear()
        System.gc()
    }

    private fun auditAsset(assetId: String): String {
        try {
            logger.debug("Asset Auditing started. Asset Id: $assetId")
            val startTimeStamp = LocalDateTime.now()
            val asset = if (useOnledgerAssetQueryCall) assetService.getAssetById(assetId) else getAssetById(assetId)
            val activeContracts = asset!!.contracts.filter { it.status == ContractStatus.ACTIVE }

            val servicesExist =
                if (customerServicesMap.contains(asset.customer!!.customerNbr!!)) customerServicesMap[asset.customer.customerNbr!!]
                else {
                    val exist = entitlementRepository.findAssetsWithServicesCount(asset.customer.customerNbr!!)
                    logger.debug("Querying Services Exist for Customer Number: ${asset.customer.customerNbr} Result: $exist")
                    customerServicesMap[asset.customer.customerNbr] = exist
                    exist
                }
            if (logger.isDebugEnabled) {
                logger.debug("Services Exist: $servicesExist")
                logger.debug("${activeContracts.size} Active Contracts Present On Asset ${asset.itemInstance}")
                val tempActiveContractNumbers = activeContracts.map { it.contractNbr +  "-" + it.contractModifier  }
                logger.debug("Active Contracts: $tempActiveContractNumbers")
            }

            if (servicesExist!!) {
                executeRule(asset, activeContracts, AssetServiceStatus.ACTIVE)
            }

            val executionTime = Duration.between(startTimeStamp, LocalDateTime.now()).toMillis()
            logger.debug("Asset Auditing completed for Asset Id: $assetId, took $executionTime ms")
        } catch (e: Exception) {
            logger.error("Something went wrong with Asset Id: $assetId", e)
            return "ERROR: ASSET_ID: $assetId"
        } finally {
            performActionRequiredAudit(assetId)
        }
        return "SUCCESS AUDIT: ASSET_ID: $assetId"
    }

    // Method to Find Active Contract record for a given assetId or asset-class of that assetId
    private fun populateContractMap(activeContract: ContractDto) {
        val contractNbrModifier = activeContract.contractNbr + "-" + activeContract.contractModifier
        contractMap[contractNbrModifier] =
            contractMap[contractNbrModifier] ?: contractService.getContractByIdForAudit(activeContract)
    }

    /*private fun lookUpAndAssignActiveContract(asset: AssetDto) {
        val assetId = asset.id!!
        logger.debug("No direct Active Contract AssetId: $assetId Trying to find any Active contract by AssetClass")
        val assetClass = asset.assetClass ?: asset.productId!!.split("-")[0]
        var contractAssets = contractAssetsRepository.findContractByAssetClassAndStatus(
            assetClass, asset.customer!!.id!!, ContractStatus.ACTIVE
        ).firstOrNull()

        // If No Contract exist for the asset class, then Find Any of the Active Contract available to this Customer
        if (contractAssets == null) {
            contractAssets = contractAssetsRepository.findFirstByCustomerIdAndStatus(
                asset.customer.id!!, ContractStatus.ACTIVE
            ).firstOrNull()
        }

        /** If Contract is not directly associated to Asset and from same asset Class
        and then add Asset to this Contract **/
        if (contractAssets != null) {
            val otherActiveContractId = contractAssets.contractId!!
            prepareAssetByAssetClassServicesAndContract(
                assetId, otherActiveContractId
            )

            /** Going to Add this Asset(without contract) to the existing Active Contract discovered
             * either from Same Asset Class or Any of the Active Contract available to this Customer
             **/
            val tmpContract = contractRepository.getOne(otherActiveContractId)
            val contractNbrModifier = tmpContract.contractNbr + "-" + tmpContract.contractModifier
            val otherActiveContract =
                contractMap[contractNbrModifier] ?: contractService.getContractById(otherActiveContractId)

            val updatedAssetList = otherActiveContract.assets + listOf(
                AssetDto(
                    id = assetId,
                    contracts = listOf(otherActiveContract),
                    itemInstance = asset.itemInstance,
                    assetServiceStatus = AssetServiceStatus.ACTIVE,
                    startDate = LocalDate.now(),
                    endDate = LocalDate.now().plusYears(1)
                )
            )
            contractMap[contractNbrModifier] = otherActiveContract.copy(assets = updatedAssetList, assetUpdated = true)
        } else {
            val tAsset = assetRepository.findById(assetId).orElseThrow { error("Asset doesn't exist") }
            assetMap[tAsset.itemInstance!!] = AssetDataWrapper(
                asset = tAsset.copy(
                    requireContract = false,
                    updatedBy = SYSTEM_USER,
                    updatedAt = LocalDateTime.now()
                ), isServiceUpdate = true, isContractUpdate = true
            )
            markAssetForNewContractRequirement(assetId)
        }
    }
*/
    private fun markAssetForNewContractRequirement(assetId: String) {
        val asset = assetRepository.findById(assetId).get()
        val assetWrapper = assetMap[asset.itemInstance]
        if (assetWrapper != null) {
            assetMap[asset.itemInstance!!] = assetWrapper.copy(asset = assetWrapper.asset.copy(requireContract = true))
        }
    }

    private fun markEndDateExpired(assetId: String) {
        val asset = assetRepository.findById(assetId).get()
        val assetWrapper = assetMap[asset.itemInstance]
        if (assetWrapper != null) {
            assetMap[asset.itemInstance!!] = assetWrapper.copy(isEndDateExpired = true)
        }
    }

    private fun executeRule(asset: AssetDto, contracts: List<ContractDto>, assetServiceStatus: AssetServiceStatus) {
        when (assetServiceStatus) {
            AssetServiceStatus.ACTIVE -> executeActiveStatusRule(asset, contracts)
            AssetServiceStatus.EXPIRED -> executeExpiredStatusRule(asset, contracts)
            AssetServiceStatus.TERMINATED -> executeTerminateStatusRule(asset, contracts)
            else -> {
                logger.error("Ignoring Status: $assetServiceStatus")
            }
        }
    }

    private fun executeActiveStatusRule(asset: AssetDto, contracts: List<ContractDto>) {
       /*   prepareAssetByAssetClassServicesAndContract(
            asset.id!!, contracts
        )*/
       automationRuleHelperService.prepareAssetByAssetClassServicesAndContract(
            asset.id!!, contracts, assetMap
        )
    }

    private fun executeExpiredStatusRule(asset: AssetDto, contracts: List<ContractDto>) {
        prepareAssetByAssetClassServicesAndContract(
            asset.id!!, contracts
        )
        if (asset.lastScannedTimeStamp != null && asset.endDate?.isBefore(asset.lastScannedTimeStamp) == true) {
            logger.debug("marking asset for New contract requirement. SubLineEndDate(${asset.endDate}) < ScanDate(${asset.lastScannedTimeStamp}) & Status: ${asset.assetServiceStatus} ItemInstance: ${asset.itemInstance}")
            markEndDateExpired(asset.id)
        }
    }

    private fun executeTerminateStatusRule(asset: AssetDto, contracts: List<ContractDto>) {
        prepareAssetByAssetClassServicesAndContract(
            asset.id!!, contracts
        )
        if (asset.lastScannedTimeStamp != null && asset.endDate?.isBefore(asset.lastScannedTimeStamp) == true) {
            logger.debug("marking asset for New contract requirement. SubLineEndDate(${asset.endDate}) < ScanDate(${asset.lastScannedTimeStamp}) & Status: ${asset.assetServiceStatus} ItemInstance: ${asset.itemInstance}")
            markEndDateExpired(asset.id)
        }
    }

    private fun getAssetClassServiceMap(customerNbr: String, assetClass: String, productId: String): List<String> {
        val assetClassProductIdServicesMap = cachingService.getCustomerAssetClassProductIdAllServiceCache(customerNbr)
        return if (assetClassProductIdServicesMap?.isNotEmpty() == true) {
            if (assetClassProductIdServicesMap[assetClass + "_" + productId]?.isNotEmpty() == true) {
                return assetClassProductIdServicesMap[assetClass + "_" + productId]?.map { it.serviceNbr } ?: emptyList()
            } else {
                return assetClassProductIdServicesMap[assetClass]?.map { it.serviceNbr } ?: emptyList()
            }
        } else emptyList()
    }

    private fun prepareAssetByAssetClassServicesAndContract(
        assetId: String, contracts: List<ContractDto>
    ) {
        var asset = assetRepository.findById(assetId).orElseThrow { error("Asset doesn't exist") }
        val existingActiveEntitlements = entitlementRepository.findServicesByAssetId(assetId)
        var suggestedEntitlements = mutableSetOf<SuggestedEntitlement>()
        val assetClassServiceMapList =
            getAssetClassServiceMap(asset.customer!!.customerNbr!!,asset.assetClass ?: asset.productId!!.split("-")[0], asset.productId!!)
        logger.debug("Sync Asset Entitlements & Contract by Asset Class:(ProductId, SerialNbr) : (${asset.productId}, ${asset.serialNbr})")
        if(slmServices.isEmpty()){
            slmServices.addAll(serviceTypeRepository.findSLMServices())
        }

        val currentEntitlements = existingActiveEntitlements.filter { it.isactive && it.serviceCategory != ServiceCategory.WARRANTY }
        val warrantyEntitlements = existingActiveEntitlements.filter { it.isactive && it.serviceCategory == ServiceCategory.WARRANTY}
        val currentAssetServiceNbrs = currentEntitlements.map { it.serviceNbr }

        if (logger.isDebugEnabled) {
            logger.debug("Active Entitlements: $currentEntitlements")
            logger.debug("Active Warranty Entitlements: $warrantyEntitlements")
            logger.debug("Expected map services: $assetClassServiceMapList")
            logger.debug("Incoming map services: $currentAssetServiceNbrs")
        }
        if (assetClassServiceMapList.isNullOrEmpty()) {
            logger.debug("No Mapping Services found for Asset Class: " + asset.assetClass)

            //Add Warranty Entitlements
            val updatedEntitlements = warrantyEntitlements.map { warrantyService ->
                contracts.forEach {
                    val contractServices = it.services
                    val t = contractServices.filter { e -> e.serviceNbr == warrantyService.serviceNbr }
                    if (t.isNotEmpty()) {
                        populateContractMap(it)
                    }
                }
                Entitlement(serviceNbr = warrantyService.serviceNbr, assetId = asset, autoUpdate = true, subLineNbr = warrantyService.subLineNbr)
            }.toMutableSet()

            asset = asset.copy(
                requireContract = false,
                updatedBy = SYSTEM_USER,
                updatedAt = LocalDateTime.now(),
                autoUpdated = true,
                //entitlements = updatedEntitlements
            )
        } else {
            var noAvailableContract = false
            val allMapServicesExist = currentAssetServiceNbrs.containsAll(assetClassServiceMapList)
            val updatedEntitlements = if (allMapServicesExist) {
                logger.debug("All map services present on the asset")
                val additionalServicesInAsset = currentAssetServiceNbrs.minus(assetClassServiceMapList.toSet())
                if (additionalServicesInAsset.isNotEmpty()) {
                    logger.debug("Additional map services present on the asset and are being removed: $additionalServicesInAsset")
                }
                val mappedServices = assetClassServiceMapList.map { serviceNbr ->
                    contracts.forEach {
                        val contractServices = it.services
                        val t = contractServices.filter { e -> e.serviceNbr == serviceNbr }
                        if (t.isNotEmpty()) {
                            populateContractMap(it)
                        }
                    }
                    //Entitlement(serviceNbr = serviceNbr, assetId = assetId, autoUpdate = true)
                }.toMutableSet()

                //Add Warranty Entitlements
                if(warrantyEntitlements.isNotEmpty()){
                    val updatedWarrantyEntitlements = warrantyEntitlements.map { warrantyService ->
                        contracts.forEach {
                            val contractServices = it.services
                            val t = contractServices.filter { e -> e.serviceNbr == warrantyService.serviceNbr }
                            if (t.isNotEmpty()) {
                                populateContractMap(it)
                            }
                        }
                        //Entitlement(serviceNbr = warrantyService.serviceNbr, subLineNbr = warrantyService.subLineNbr, assetId = assetId, autoUpdate = true)
                    }.toMutableSet()
                    //mappedServices.addAll(updatedWarrantyEntitlements)
                }
                mappedServices
            } else {
                val mappedServices = assetClassServiceMapList.intersect(currentAssetServiceNbrs.toSet())
                val assetClass = asset.assetClass ?: asset.productId!!.split("-")[0]
                if (mappedServices.isNotEmpty()) {
                    logger.debug("At least one mapped service present in the asset's services: $mappedServices")

                    //Filter SLM Services for Assets under warranty
                    val updatedCustomerMap =  if(warrantyEntitlements.isNotEmpty()){
                        assetClassServiceMapList.minus(slmServices)
                    }else{
                        assetClassServiceMapList
                    }

                    val existingContractAssets = mutableListOf<ContractAssets>()
                    mappedServices.forEach { serviceNbr ->
                        contracts.forEach {
                            val contractServices = it.services
                            val t = contractServices.filter { e -> e.serviceNbr == serviceNbr }
                            if (t.isNotEmpty()) {
                                populateContractMap(it)
                                val ca = contractAssetsRepository.findContractAssetsByContractIdAndAssetId (it.id!!, assetId)
                                existingContractAssets.addAll(ca)
                            }
                        }
                    }
                    //val storeExisting = asset.entitlements.filter { mappedServices.contains (it.serviceNbr) }

                    val result = processAlternativeContracts(
                        updatedCustomerMap.minus(mappedServices.mapNotNull { it }.toSet()),
                        asset.id!!,
                        asset.customer!!.customerNbr!!,
                        asset.itemInstance!!,
                        assetClass
                    )
                    val entitlements = result.first
                    if (entitlements.isEmpty()) {
                        noAvailableContract = true
                    } else {
                        val updatedContracts = result.second
                        val updatedContractAssets = updatedContracts.map {
                            val j = contractAssetsRepository.findContractAssetsByContractId(it).last()
                            j.copy(id = null, assetId =null, itemInstanceNbr = null)
                        }
                        existingContractAssets.addAll(updatedContractAssets)
                        //asset = asset.copy(contractAssets = existingContractAssets.toMutableSet())
                    }
                    //entitlements.addAll(storeExisting)

                    //Add Warranty Entitlements
                    if(warrantyEntitlements.isNotEmpty()){
                        val updatedWarrantyEntitlements = warrantyEntitlements.map { warrantyService ->
                            contracts.forEach {
                                val contractServices = it.services
                                val t = contractServices.filter { e -> e.serviceNbr == warrantyService.serviceNbr }
                                if (t.isNotEmpty()) {
                                    populateContractMap(it)
                                }
                            }
                            //Entitlement(serviceNbr = warrantyService.serviceNbr, subLineNbr = warrantyService.subLineNbr, assetId = assetId, autoUpdate = true)
                        }.toMutableSet()
                        //entitlements.addAll(updatedWarrantyEntitlements)
                    }
                    entitlements
                } else {
                    logger.debug("None of the expected map services present on the asset")
                    if (asset.lastScannedTimeStamp != null
                        && asset.lastScannedTimeStamp!!.isAfter(
                            LocalDate.now().minusDays(assetScannedIntheLastNdays)
                        )
                    ) {
                        logger.debug("Asset last scanned on: ${asset.lastScannedTimeStamp} : Before days: $assetScannedIntheLastNdays")

                        //Filter SLM Services for Assets under warranty
                        val updatedMapServices = if(warrantyEntitlements.isNotEmpty()){
                            assetClassServiceMapList.minus(slmServices)
                        }else{
                            assetClassServiceMapList
                        }

                        val result = processAlternativeContracts(
                            updatedMapServices,
                            asset.id!!,
                            asset.customer!!.customerNbr!!,
                            asset.itemInstance!!,
                            assetClass
                        )
                        noAvailableContract = assetClassServiceMapList.size != result.first.size
                        if (result.first.isNotEmpty()) {
                            val updatedContracts = result.second
                            val updatedContractAssets = updatedContracts.map {
                                val j = contractAssetsRepository.findContractAssetsByContractId(it).last()
                                j.copy(id = null, assetId =null, itemInstanceNbr = null)
                            }.toMutableSet()
                            //asset = asset.copy(contractAssets = updatedContractAssets)
                        }
                        val entitlements = result.first

                        //Add Warranty Services
                        if(warrantyEntitlements.isNotEmpty()){
                            val updatedWarrantyEntitlements = warrantyEntitlements.map { warrantyService ->
                                contracts.forEach {
                                    val contractServices = it.services
                                    val t = contractServices.filter { e -> e.serviceNbr == warrantyService.serviceNbr }
                                    if (t.isNotEmpty()) {
                                        populateContractMap(it)
                                    }
                                }
                                //Entitlement(serviceNbr = warrantyService.serviceNbr, subLineNbr = warrantyService.subLineNbr, assetId = assetId, autoUpdate = true)
                            }.toMutableSet()
                            //entitlements.addAll(updatedWarrantyEntitlements)
                        }
                        entitlements
                    } else {
                        logger.info("Asset last time scan is not qualified as recent scan $assetId")
                        mutableSetOf()
                    }
                }
            }
            //logger.info("updatedEntitlements:${updatedEntitlements.map { it.serviceNbr }}")
            logger.info("Current SuggestedEntitlements .. ${asset.suggestedEntitlements}")
            if (updatedEntitlements.isNotEmpty()) {
               if(asset.suggestedEntitlements.isNotEmpty()) suggestedEntitlementRepository.deleteAssetSuggestedEntitlements(assetId)
               // suggestedEntitlements = constructSuggestedEntitlements(updatedEntitlements, existingActiveEntitlements)
            }

            val suggestedServicesToAdd = suggestedEntitlements
                .filter { it.isactive && it.recommendedAction ==RecommendedEntitlementAction.ADD }
                .mapNotNull { it.serviceNbr }
            logger.info("suggestedServicesToAdd:$suggestedServicesToAdd")

            val suggestedServicesToRemove = suggestedEntitlements
                .filter { it.isactive && it.recommendedAction ==RecommendedEntitlementAction.REMOVE }
                .mapNotNull { it.serviceNbr }
            logger.info("suggestedServicesToRemove:$suggestedServicesToRemove")

            asset = asset.copy(
                requireContract = false,
                noAvailableContract = noAvailableContract,
                updatedBy = SYSTEM_USER,
                updatedAt = LocalDateTime.now(),
                autoUpdated = true,
                //entitlements = updatedEntitlements
                //entitlements = existingActiveEntitlements, // Keep CFS entitlements(Active) unmodified
                suggestedEntitlements = suggestedEntitlements, // Persist Suggested entitlements in new recommended_entitlements table
                suggestedServicesToAdd = suggestedServicesToAdd,
                suggestedServicesToRemove = suggestedServicesToRemove

            )
        }
        assetMap[asset.itemInstance!!] = AssetDataWrapper(
            asset = asset, isServiceUpdate = true, isContractUpdate = true
        )
    }

    private fun findAlternativeContractsForAssetClassAndService(
        assetId: String,
        customerNbr: String,
        serviceNbr: String,
        assetClass: String
    ): Set<Array<Any>> {
        return entitlementRepository.findAlternativeContractsForAssetClassAndService(
            assetId,
            customerNbr,
            serviceNbr,
            assetClass
        ).toSet()
    }

    private fun processAlternativeContracts(
        assetClassServiceMapList: List<String>,
        assetId: String,
        customerNbr: String,
        assetItemInstance: String,
        assetClass: String
    ): Pair<MutableSet<Entitlement>, MutableSet<String>> {
        logger.info("Processing alternate contract for asset: $assetId")
        val entitlements = mutableSetOf<Entitlement>()
        val contractIds = mutableSetOf<String>()
        assetClassServiceMapList.forEach { serviceNbr ->
            logger.debug("Evaluating service nbr $serviceNbr for asset class $assetClass")
            val contracts =
                findAlternativeContractsForAssetClassAndService(assetId, customerNbr, serviceNbr, assetClass).map {
                    PotentialContract(
                        id = it[2].toString(),
                        contractNumber = it[0].toString(),
                        contractModifier = it[1].toString(),
                        assetCount = it[3].toString().toInt()
                    )
                }
            val contract = determinePotentialContract(contracts)
            if (contract != null) {
                contractIds.add(contract.id)
                val identifier = "${contract.contractNumber}-${contract.contractModifier}"
                val newContract =
                    contractMap[identifier] ?: contractService.getContractById(contract.id)
                val updatedAssetList = newContract.assets + listOf(
                    AssetDto(
                        id = assetId,
                        contracts = listOf(newContract),
                        itemInstance = assetItemInstance,
                        assetServiceStatus = AssetServiceStatus.ACTIVE,
                        startDate = LocalDate.now(),
                        endDate = LocalDate.now().plusYears(1)
                    )
                )
                contractMap[identifier] = newContract.copy(assets = updatedAssetList, assetUpdated = true)
                //entitlements.add(Entitlement(serviceNbr = serviceNbr, assetId = assetId, autoUpdate = true))
            }
        }
        return Pair(first = entitlements, second = contractIds)
    }

    private fun prepareAssetForWarrantyContract(
        assetId: String
    ) {
        var asset = assetRepository.findById(assetId).orElseThrow { error("Asset doesn't exist") }
        //val entitlements = asset.entitlements.filter { it.isactive && !it.isdeleted }
        //logger.info("Processing Warranty Contract: entitlements: $entitlements")

        asset = asset.copy(
            requireContract = false,
            updatedBy = SYSTEM_USER,
            updatedAt = LocalDateTime.now(),
           // entitlements = entitlements.toMutableSet()
        )

        assetMap[asset.itemInstance!!] = AssetDataWrapper(
            asset = asset, isServiceUpdate = true, isContractUpdate = true
        )
    }

    private fun performActionRequiredAudit(assetId: String) {
        try {
            val tAsset: Asset = assetRepository.findById(assetId).get()
            val assetWrapper = assetMap[tAsset.itemInstance!!]
            if (assetWrapper != null) {
                val asset = assetWrapper.asset
                val missingAttribute: MutableList<String> = mutableListOf()
                for (attribute in MandatoryAssetAttribute.values().toList()) {
                    val propertyValue: Any? = readInstanceProperty(asset, attribute.entityProperty)

                    if (propertyValue == null || (propertyValue is List<*> && propertyValue.isEmpty())) {
                        missingAttribute.add(attribute.name)
                    } else if (propertyValue is String) {
                        if (propertyValue.isBlank()) missingAttribute.add(attribute.name)
                    }
                }

                if (!asset.customer?.customerNbr.isNullOrBlank()) {
                    val assetClass = asset.assetClass ?: asset.productId!!.split("-")[0]
                    val serviceList = cachingService.getCustomerAssetClassAllServiceCache(asset.customer?.customerNbr!!)
                        ?.get(assetClass)
                    if (serviceList.isNullOrEmpty()) {
                        missingAttribute.add("NoServicesInAssetClassMapping")
                    }
                }

                if (asset.site?.latitude.isNullOrEmpty() || asset.site?.longitude.isNullOrEmpty()) {
                    missingAttribute.add("SiteLatitudeOrLongitudeMissing")
                }

                if (asset.requireContract) {
                    missingAttribute.add("RequiresContract")
                }

                if (asset.newLocationScan) {
                    missingAttribute.add("NewLocationScanned")
                }

                if (assetWrapper.isEndDateExpired) {
                    missingAttribute.add("EndDateExpired")
                }

                assetMap[tAsset.itemInstance] = assetWrapper.copy(
                    asset = asset.copy(
                        missingAttributes = if(missingAttribute.isNotEmpty()) missingAttribute.joinToString(separator = ",") else null,
                        actionRequired = missingAttribute.isNotEmpty() || asset.noAvailableContract
                    )
                )
            }
        } catch (e: Exception) {
            logger.error("something went wrong for performActionRequiredAudit. AssetId: $assetId")
        }
    }

    private fun getAssetById(assetId: String): AssetDto? {
        val assetOptional = assetRepository.findById(assetId)
        val asset = if (assetOptional.isPresent) assetOptional.get().toAssetDtoWithServices() else null
        if (asset != null) {
            if(asset.contracts.isNotEmpty()) {
                val contractIds = asset.contracts.map { it.id!! }
                val contracts = contractRepository.findAllByContractIds(contractIds)
                if (!contracts.isNullOrEmpty()){
                    val contractDtos = contracts!!.map {
                        ContractDto(
                            id = it.id!!,
                            contractNbr = it.contractNbr,
                            contractModifier = it.contractModifier,
                            status = it.status,
                            category = it.category,
                            ncrId = it.ncrId,
                            startDate = it.startDate,
                            endDate = it.endDate,
                            customer = it.customer?.toCustomerDto(),
                            //services = it.entitlements.map { entitlement ->  entitlement.toEntitlementDto() }
                        )
                    }
                    return asset.copy(contracts = contractDtos)
                }
            }
            return asset
        }
        return null
    }

    private fun compare(before: AssetDto, after: AssetDto) {
        val beforeActiveContracts = before.contracts.filter { it.status == ContractStatus.ACTIVE }
        val afterActiveContracts = after.contracts.filter { it.status == ContractStatus.ACTIVE }
        if (beforeActiveContracts.size != afterActiveContracts.size) {
            val beforeContracts = beforeActiveContracts.map {
                it.contractNbr + "-" + it.contractModifier
            }
            val afterContracts = afterActiveContracts.map {
                it.contractNbr + "-" + it.contractModifier
            }
            logger.info ("API_SERVICE_DIFF_CONTRACTS: BEFORE: $beforeContracts")
            logger.info ("API_SERVICE_DIFF_CONTRACTS: AFTER: $afterContracts")
        } else {
            val beforeContracts = beforeActiveContracts.map {
                it.contractNbr + "-" + it.contractModifier
            }
            val afterContracts = afterActiveContracts.map {
                it.contractNbr + "-" + it.contractModifier
            }
            if (!beforeContracts.containsAll(afterContracts)) {
                logger.info ("API_SERVICE_DIFF_CONTRACTS_SAMESIZE: BEFORE: $beforeContracts")
                logger.info ("API_SERVICE_DIFF_CONTRACTS_SAMESIZE: AFTER: $afterContracts")
            }
        }
        val beforeServices = before.services
        val afterServices = after.services
        if (beforeServices.size != afterServices.size) {
            val beforeServiceNbrs = beforeServices.map {
                it.serviceNbr
            }
            val afterServiceNbrs = afterServices.map {
                it.serviceNbr
            }
            logger.info ("API_SERVICE_DIFF_SERVICES: BEFORE: $beforeServiceNbrs")
            logger.info ("API_SERVICE_DIFF_SERVICES: AFTER: $afterServiceNbrs")
        } else {
            val beforeServiceNbrs = beforeServices.map {
                it.serviceNbr
            }
            val afterServiceNbrs = afterServices.map {
                it.serviceNbr
            }
            if (!beforeServiceNbrs.containsAll(afterServiceNbrs)) {
                logger.info ("API_SERVICE_DIFF_SERVICES_SAMESIZE: BEFORE: $beforeServiceNbrs")
                logger.info ("API_SERVICE_DIFF_SERVICES_SAMESIZE: AFTER: $afterServiceNbrs")
            }
        }
    }

    override fun performScannedLocationAudit(
        assetId: String, scannedLatitude: String, scannedLongitude: String, modifiedBy: String, scanTimeStamp: LocalDate
    ): GeoTagScanProcessingStatus {
        var asset: Asset = assetRepository.findById(assetId).get()

        if(assetMap.contains(asset.itemInstance!!)){
            flushAssets()
            waitForFlushAssets()
            asset = assetRepository.findById(assetId).get()
        }

        if(flushAssetsMap.containsKey(asset.itemInstance)){
            waitForFlushAssets()
            asset = assetRepository.findById(assetId).get()
        }

        val processingStatus =
        if (asset.site != null && (asset.site!!.latitude.isNullOrBlank() || asset.site!!.longitude.isNullOrBlank())) {
            logger.debug("Site Geotag Missing. Site Id: " + asset.site!!.ncrSiteId)
            GeoTagScanProcessingStatus.SiteGeoTagMissing
        }
        else if(scannedLatitude.isBlank() || scannedLongitude.isBlank()){
            GeoTagScanProcessingStatus.TaskGeoTagMissing
        }
        else if (asset.site != null && isScanGeotagWithinPrescribedGeotag(
                asset.site!!.latitude!!, asset.site!!.longitude!!, scannedLatitude, scannedLongitude
            )
        )
        {
            logger.debug("Scan Within Range of the Asset's existing site")
            updateLocation(
                assetId, LocationUpdateData(
                    autoMoved = asset.autoMoved,
                    newSite = asset.site!!,
                    modifiedBy = modifiedBy,
                    scanLatitude = scannedLatitude,
                    scanLongitude = scannedLongitude,
                    scanTimeStamp = scanTimeStamp,
                    locationVerificationStatus = AssetLocationVerificationStatus.Verified
                )
            )
            GeoTagScanProcessingStatus.GeotagVerifiedSite
        } else {
            val site = findCustomerSiteInScannedRange(
                asset.customer!!, scannedLatitude, scannedLongitude
            ) //Check if any matching site exist from existing Customer Site's
            if (site != null) {
                updateLocation(
                    assetId, LocationUpdateData(
                        autoMoved = true,
                        newSite = site,
                        modifiedBy = modifiedBy,
                        scanLatitude = scannedLatitude,
                        scanLongitude = scannedLongitude,
                        scanTimeStamp = scanTimeStamp,
                        locationVerificationStatus = AssetLocationVerificationStatus.UnVerified
                    )
                ) //Auto Moved to New Site
                GeoTagScanProcessingStatus.AutoMoved
            } else {
                validateUpdateNewScannedLocation(asset, scannedLatitude, scannedLongitude)
                GeoTagScanProcessingStatus.UnknownLocationScanned
            }
        }
        return processingStatus
    }

    private fun isScanGeotagWithinPrescribedGeotag(
        siteLatitude: String, siteLongitude: String, scannedLatitude: String, scannedLongitude: String
    ): Boolean {
        try {
            val diffDistance = haversineDistance(
                siteLatitude.toDouble(),
                siteLongitude.toDouble(),
                scannedLatitude.toDouble(),
                scannedLongitude.toDouble()
            )
            return diffDistance <= validAddressRadius.toDouble()
        }catch (ne: NumberFormatException){
            throw NumberFormatException("Invalid latitude or longitude")
        }
    }

    private fun validateUpdateNewScannedLocation(asset: Asset, scannedLatitude: String, scannedLongitude: String) {
        //Update first new unknown location scan if no new location scan already exists for this asset
        if (asset.scanLatitude.isNullOrBlank() || asset.scanLongitude.isNullOrBlank()) {
            assetRepository.updateScannedLatitudeLongitude(asset.id!!, scannedLatitude, scannedLongitude)
        } else {
            //Check for 2nd unknown scan is in near-proximity or same to last Scanned location
            // if not then update new location scan as first new scan
            // else mark the asset for new location scan and action Required flagged for user to create new Site/Location
            val diffDistance = haversineDistance(
                scannedLatitude.toDouble(),
                scannedLongitude.toDouble(),
                asset.scanLatitude!!.toDouble(),
                asset.scanLongitude!!.toDouble()
            )
            if (diffDistance > validAddressRadius.toDouble()) {
                // Since the 2nd unknown scan is away by more than the prescribed limit from the first Unknown scan,
                // it will be treated as a New Unknown Scan
                assetRepository.updateScannedLatitudeLongitude(asset.id!!, scannedLatitude, scannedLongitude)
            } else {
                assetRepository.setUnknownLocationScannedAndActionRequired(
                    assetId = asset.id!!,
                    scanLatitude = scannedLatitude,
                    scanLongitude = scannedLongitude,
                    newLocationScan = true,
                    actionRequired = true
                )
            }
        }
    }

    private fun findCustomerSiteInScannedRange(
        customer: Customer, scannedLatitude: String, scannedLongitude: String
    ): Site? {
        val customerSiteList = cachingService.getCustomerSiteCache(customer.customerNbr!!)
        val filteredSites = customerSiteList?.filter { (!it.latitude.isNullOrBlank() && !it.longitude.isNullOrBlank()) && it.siteStatusCode != AccountSiteStatus.I }
        return filteredSites
            ?.firstOrNull { siteRecord ->
                isScanGeotagWithinPrescribedGeotag(
                    siteRecord.latitude!!, siteRecord.longitude!!, scannedLatitude, scannedLongitude
                )
            }?.let { siteRecord ->
                siteRepository.findByNcrSiteId(siteRecord.siteNbr)
            }
    }

    /**
     * Haversine formula used to get distances between two points on a sphere from their longitudes and latitudes.
     * @return Distance in kilometer s
     */
    override fun haversineDistance(sourceLat: Double, sourceLong: Double, destLat: Double, destLong: Double): Double {
        val earthRadiusKm = 6372.8
        val dLat = Math.toRadians(destLat - sourceLat)
        val dLon = Math.toRadians(destLong - sourceLong)
        val originLat = Math.toRadians(sourceLat)
        val destinationLat = Math.toRadians(destLat)

        val a =
            sin(dLat / 2).pow(2.toDouble()) + sin(dLon / 2).pow(2.toDouble()) * cos(originLat) * cos(destinationLat)
        val c = 2 * asin(sqrt(a))
        return earthRadiusKm * c
    }

    override fun waitForFlushAssets() {
        assetsFlushFutures.forEach { it.get() }
        assetsFlushFutures.clear()
    }

    override fun terminateAutomation() {
        try {
            if (auditingLock.isLocked) {
                isResetRequested = true
                logger.info("Waiting for Automation to finish termination")
                auditingLock.lock()
                auditingLock.unlock()
                logger.info("Automation terminated")
                isResetRequested = false
            }
        }catch (e: Exception){
            logger.error("Could not terminate Automation Process")
        }
    }

    private fun createAuditLogEntry(totalAsset: Int, contractRequiredAssetCount: Int): String {
        val saveFile = fileUploadLogService.saveFile(
            FileUploadLog(
                srcFile = "Automation Rule Job[Processed Assets: $totalAsset (NoActiveContractAssetCount: $contractRequiredAssetCount)]",
                fileType = FileType.auto_rule_job,
                uploadedBy = SYSTEM_USER,
                progressStatus = FileUploadStatus.InProgress,
                action = FileImpexAction.UPLOAD
            )
        )
        return saveFile.id!!
    }

    private fun auditLogExecutionStats(
        logId: String,
        progressStatus: FileUploadStatus,
        successCount: Int,
        startTimeStamp: LocalDateTime,
        failedCount: Int = 0
    ) {
        fileUploadLogRepository.updateProgressStatus(
            fileId = logId,
            progressStatus = progressStatus,
            successCount = successCount,
            failedCount = failedCount,
            executionTime = Duration.between(startTimeStamp, LocalDateTime.now()).toMillis()
        )
    }

    private fun determinePotentialContract(contracts: List<PotentialContract>): PotentialContract? {
        return if (contracts.isEmpty()) {
            null
        } else if (contracts.size == 1) {
            logger.debug("Determining potential contract: One Contract Found: ${contracts.first().contractNumber}-${contracts.first().contractModifier}")
            contracts.first()
        } else {
            logger.debug("Determining potential contract: ${contracts.size} Contracts Found : $contracts")
            val maxAssets = contracts.map { it.assetCount }.max()
            logger.debug("Maximum Number of Assets found in the Contracts: $maxAssets")

            val contractsWithMaxAssets = contracts.filter { it.assetCount == maxAssets }
            if (contractsWithMaxAssets.size == 1) {
                logger.debug("Picking the contract with Maximum Assets: ${contractsWithMaxAssets.first()}")
                contractsWithMaxAssets.first()
            } else {
                logger.debug("Looking for the highest Contract Number")

                val highestContractNumber = contractsWithMaxAssets.map { it.contractNumber.toInt() }.max().toString()
                val contractsWithHighestNumber = contractsWithMaxAssets.filter { it.contractNumber == highestContractNumber }
                if (contractsWithHighestNumber.size == 1) {
                    logger.debug("Chosen Contract: ${contractsWithHighestNumber.first()}")
                    contractsWithHighestNumber.first()
                } else {
                    logger.debug("Looking at Contract Modifier")
                    try {
                        val contractsWithModifiers = contractsWithHighestNumber.map {
                            val m = it.contractModifier.substring(1).toInt()
                            it.copy(modifierValue = m)
                        }
                        val chosenOne = contractsWithModifiers.maxBy { it.modifierValue!! }
                        logger.debug("Chosen Contract based on Contract Modifier: $chosenOne")
                        chosenOne
                    } catch (e: Exception) {
                        logger.error("Exception Processing Contract Modifier as Number {}", e.message)
                        null
                    }
                }
            }
        }
    }

    private fun updateLocation(assetId: String, locationUpdateData: LocationUpdateData) {
        assetsFlushed = false
        val assetOptional: Optional<Asset> = assetRepository.findById(assetId)
        if (assetOptional.isPresent) {
            val modifiedAsset = assetOptional.get().copy(
                site = locationUpdateData.newSite,
                autoMoved = locationUpdateData.autoMoved ?: assetOptional.get().autoMoved,
                updatedBy = locationUpdateData.modifiedBy,
                lastScannedTimeStamp = locationUpdateData.scanTimeStamp,
                locationVerificationStatus = locationUpdateData.locationVerificationStatus,
                scanLatitude = locationUpdateData.scanLatitude,
                scanLongitude = locationUpdateData.scanLongitude,
                newLocationScan = false,
                previousSiteNbr = assetOptional.get().site?.ncrSiteId,
                previousCustomerNbr = assetOptional.get().customer?.customerNbr
            )

            if (assetMap.contains(modifiedAsset.itemInstance!!) || assetMap.size >= assetFlowBatchCount) {
                if (assetMap.size >= assetFlowBatchCount) {
                    logger.info("Updating Assets On Ledger: ${assetMap.size}")
                } else {
                    logger.info("Updating Assets On Ledger early: ${assetMap.size}")
                }
                // Perform ledger update asynchronously
                onLedgerAssetCreateUpdateAsync(assetMap.toMutableMap(), true)
                assetMap.clear()
                assetsFlushed = true
            }
            assetMap[modifiedAsset.itemInstance] = AssetDataWrapper(
                asset = modifiedAsset, isServiceUpdate = false, isContractUpdate = false
            )
        } else {
            throw DataIntegrityViolationException("No Such asset exists $assetId")
        }
    }

    private fun onLedgerAssetCreateUpdateAsync(assetMap: Map<String, AssetDataWrapper>, scanProcessed: Boolean){
        // If Aysnc Job running for asset, wait for it to finish
        if(assetMap.filter { flushAssetsMap.containsKey(it.key) }.isNotEmpty()){
            waitForFlushAssets()
        }
        flushAssetsMap.putAll(assetMap)

        // Submit Task and add future to list
        val future = threadPoolTaskExecutor.submit {
            try {
                assetService.onLedgerAssetCreateUpdate(assetMap, scanProcessed)
                assetMap.forEach { flushAssetsMap.remove(it.key) }
            }catch(e: Exception){
                logger.error("Error processing onLedger asset update: ${e.message}", e)
            }
        }
        assetsFlushFutures.add(future)
    }

    override fun flushAssets() {
        if (assetMap.isEmpty()) {
            logger.info("No assets pending")
        } else {
            logger.info("Flushing Assets to Onledger: ${assetMap.size}")
            //assetService.onLedgerAssetCreateUpdate(assetMap)
            onLedgerAssetCreateUpdateAsync(assetMap.toMutableMap(), true)
            assetMap.clear()
        }
    }

    override fun assetsFlushed() = assetsFlushed

    /**
     * Build Suggested Entitlements object with 'Recommended Action'
     * @param updatedEntitlements (latest derived from automation Rule)
     * @param currentActiveEntitlements (current CFS entitlements)
     */
    private fun constructSuggestedEntitlements(
        updatedEntitlements: Set<Entitlement>,
        currentActiveEntitlements: Set<Entitlement>
    ): MutableSet<SuggestedEntitlement> {
        logger.info("Inside constructSuggestedEntitlements()...")
        val suggestedEntitlements = mutableSetOf<SuggestedEntitlement>()

        val currentActiveServiceNbrList = currentActiveEntitlements
            .filter { it.isactive }
            .mapNotNull { it.serviceNbr }
            .toSet()
        val updatedServiceNbrList = updatedEntitlements.mapNotNull { it.serviceNbr }.toSet()

        // Suggested Entitlements to ADD
        updatedEntitlements.filter { it.serviceNbr !in currentActiveServiceNbrList }
            .mapTo(suggestedEntitlements) { it.toSuggestedEntitlement(RecommendedEntitlementAction.ADD,false) }

        // Suggested Entitlements to REMOVE
        val servicesToRemove = currentActiveServiceNbrList - updatedServiceNbrList
        logger.info("Services to remove: $servicesToRemove")

        currentActiveEntitlements.filter { it.serviceNbr in servicesToRemove }
            .mapTo(suggestedEntitlements) { it.toSuggestedEntitlement(RecommendedEntitlementAction.REMOVE,false) }

        logger.info("Suggested Entitlements: $suggestedEntitlements")
        return suggestedEntitlements
    }
    /**
     * Force-exits all assets still remaining in the audit queue after the job completes.
     * Updates scan_processed=true and stamps a remark so any stuck assets don't re-enter
     * the next job run unnecessarily.
     */
    private fun forceExitAuditQueue() {
        try {
            logger.info("Force-exiting audit queue: marking all remaining scan_processed=false assets as processed")
            assetRepository.forceExitAuditQueue()
            logger.info("Force-exit audit queue completed successfully")
        } catch (e: Exception) {
            logger.error("Failed to force-exit audit queue", e)
        }
    }

}
data class PotentialContract(
    val contractNumber: String,
    val contractModifier: String,
    val id: String,
    val assetCount: Int,
    val modifierValue: Int? = -1
)
