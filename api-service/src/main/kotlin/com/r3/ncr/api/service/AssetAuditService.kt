package com.r3.ncr.api.service

import com.r3.ncr.api.client.dto.AssetDataWrapper
import com.r3.ncr.api.config.SYSTEM_USER
import com.r3.ncr.api.dto.AssetDto
import com.r3.ncr.api.dto.ContractDto
import com.r3.ncr.api.dto.toModel
import com.r3.ncr.api.enums.FileImpexAction
import com.r3.ncr.api.enums.FileType
import com.r3.ncr.api.enums.FileUploadStatus
import com.r3.ncr.api.extensions.*
import com.r3.ncr.api.model.*
import com.r3.ncr.api.model.enum.MandatoryAssetAttribute
import com.r3.ncr.api.repository.*
import com.r3.ncr.api.service.support.CachingService
import com.r3.ncr.cordapp.states.ServiceCategory
import com.r3.ncr.cordapp.states.asset.AssetLocationVerificationStatus
import com.r3.ncr.cordapp.states.asset.AssetServiceStatus
import com.r3.ncr.cordapp.states.contract.ContractStatus
import org.slf4j.Logger
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Value
import org.springframework.scheduling.annotation.Scheduled
import org.springframework.stereotype.Service
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.util.concurrent.TimeUnit
import java.util.concurrent.locks.ReentrantLock
import kotlin.math.*

interface AssetAuditService {
    fun auditAssets(): List<String>
    fun performScannedLocationAudit(
        assetId: String, scannedLatitude: String, scannedLongitude: String, modifiedBy: String, scanTimeStamp: LocalDate
    ): GeoTagScanProcessingStatus?

    fun haversineDistance(sourceLat: Double, sourceLong: Double, destLat: Double, destLong: Double): Double

}

enum class GeoTagScanProcessingStatus {
    SiteGeoTagMissing, GeotagVerifiedSite, AutoMoved, UnknownLocationScanned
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
    @Value("\${valid-address-radius}") val validAddressRadius: String,
    @Value("\${asset-flow-batch-count}") val assetFlowBatchCount: Int
) : AssetAuditService {
    val logger: Logger = LoggerFactory.getLogger(this::class.java)
    private var auditingLock: ReentrantLock = ReentrantLock()

    private val assetMap: MutableMap<String, AssetDataWrapper> = mutableMapOf()
    private val contractMap: MutableMap<String, ContractDto> = mutableMapOf()

    @Value("\${asset_scanned_in_the_last_number_of_days:60}")
    private val assetScannedIntheLastNdays: Long = 60

    /**
     * Scheduled Job to Audit the Asset for cases such as missing data, geocode mismatch, entitlements mismatch
     * frequency could be once in midnight
     */
    @Scheduled(cron = "0 0 2 * * *")
    override fun auditAssets(): List<String> {
        val isLockAcquired = auditingLock.tryLock(1, TimeUnit.HOURS)
        logger.info("Audit asset Job acquired lock: $isLockAcquired")
        if (isLockAcquired) {
            prepareJobPrerequisite()
            try {
                val startTimeStamp = LocalDateTime.now()
                val scanProcessPendingAssetIds = mutableSetOf<String>()
                scanProcessPendingAssetIds.addAll(assetRepository.listWithActiveContractAndPendingScanProcess().toSet())
                logger.info ("AAAA: FIRST QUERY: $scanProcessPendingAssetIds")
                val contractRequiredAssets = assetRepository.listAllContractRequiredAsset().toSet()
                logger.info ("AAAA: SECOND QUERY: $contractRequiredAssets")
                scanProcessPendingAssetIds.addAll(contractRequiredAssets)

                if (scanProcessPendingAssetIds.isNotEmpty()) {
                    val auditLogId = createAuditLogEntry(scanProcessPendingAssetIds.size, contractRequiredAssets.size)
                    executeAssetsAutomationRule(scanProcessPendingAssetIds.toList(), auditLogId, startTimeStamp)
                    val durationTook = Duration.between(startTimeStamp, LocalDateTime.now()).toMillis()
                    logger.info("Job completed. took $durationTook ms")
                } else {
                    logger.info("No Assets to process")
                }
            } catch (e: Exception) {
                logger.error("Error while auditing assets", e)
            } finally {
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
        cachingService.purgeAllCache()
    }

    private fun executeAssetsAutomationRule(assetIds: List<String>, auditLogId: String, startTimeStamp: LocalDateTime) {
        logger.info("Asset processing by Automation Rule initiated. Asset count: ${assetIds.size}")
        try {
            assetIds.forEachIndexed { i, assetId ->
                try {
                    auditAsset(assetId)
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
            if (assetMap.isNotEmpty()) {
                assetService.onLedgerAssetCreateUpdate(assetMap, false)
            }

            if (contractMap.isNotEmpty() && (forceContractFlow || contractMap.size >= 10)) {
                logger.info("No's of contract to process ${contractMap.size}")
                contractMap.values.forEach { contractDto ->
//                    logger.info("EEEE: PROCESSING CONTRACT ${contractDto.contractNbr}")
//                    val tmp = contractDto.assets.map { it.itemInstance!! }
//                    logger.info("EEEE: ASSETS ASSOCIATED WITH CONTRACT ${tmp}")
                    val services = assetService.getConsolidatedServicesByAssetIds(contractDto.assets.map { it.id!! })
//                    logger.info("EEEE: CONSOLIDATED SERVICES FOR THESE ASSETS ${services}")
                    val updatedEntitlements = services.map { serviceNbr ->
                        val e = entitlementRepository.findOneByContractAndServiceNbr (contractDto.id!!, serviceNbr)
                        if (e.isPresent) {
                            Entitlement(
                                serviceNbr = serviceNbr,
                                contractId = contractDto.id,
                                serviceCategory = e.get().serviceCategory
                            )
                        } else {
//                            contractDto.assets.map { asset->
//                                val temp = entitlementRepository.findOneByAssetAndServiceNbr(asset.id!!, serviceNbr)
//                                if (temp.isPresent) {
//                                    Entitlement(
//                                        serviceNbr = serviceNbr,
//                                        contractId = contractDto.id,
//                                        serviceCategory = temp.get().serviceCategory
//                                    )
//                                } else {
//                                    null
//                                }
//                            }.filterNotNull().firstOrNull()
                            null
                        }
                    }.filterNotNull().toMutableSet()
//                    logger.info("EEEE: UPDATED ENTITLEMENTS FOR CONTRACT ${updatedEntitlements}")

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

                    contractService.onLedgerContractCreateUpdate(
                        contractDto.toModel(
                            updatedBy = SYSTEM_USER, assets = updatedAssets
                        ).copy(
                            entitlements = updatedEntitlements,
                            customer = Customer(id = customerCache!!.id, customerNbr = customerCache.customerNbr),
                            autoUpdated = true
                        )
                    )
                }
                contractMap.clear()
                logger.info("Contracts processed successfully")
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
            val asset = assetService.getAssetById(assetId)
            val activeContract = asset.contracts.firstOrNull { it.status == ContractStatus.ACTIVE }
            val activeContracts = asset.contracts.filter { it.status == ContractStatus.ACTIVE }

            // DEBUG START
            logger.info("BBBB: ${activeContracts.size} ACTIVE CONTRACTS PRESENT ON ASSET ${asset.itemInstance}")
            val tempActiveContractNumbers = activeContracts.map { it.contractNbr +  "-" + it.contractModifier  }
            logger.info("BBBB: ACTIVE CONTRACT NUMBERS : $tempActiveContractNumbers")
//            activeContracts.forEach {
//                it.services.forEach { entitlement->
//                    val tmp = entitlementRepository.findOneByContractAndServiceNbrAnyStatus(it.id!!, entitlement.serviceNbr!!)
//                    if (tmp.isPresent()) {
//                        logger.info("BBBB: Contract Number: ${it.contractNbr} Service Nbr: ${tmp.get().serviceNbr} Status: ${tmp.get().serviceStatus}")
//                    }
//                }
//            }
            // DEBUG END

            val warrantyEntitlements = asset.services.filter { it.serviceCategory == ServiceCategory.WARRANTY && it.active }
            if (warrantyEntitlements.isNotEmpty()) {
                logger.info("BBBB: WARRANTY SERVICE FOUND : $warrantyEntitlements")
                activeContracts.forEach {
                    populateContractMap(it)
                }
                prepareAssetForWarrantyContract(asset.id!!)
            } else {
                if (activeContracts.isNotEmpty()) {
                    activeContracts.forEach {
                        populateContractMap(it)
                        executeRule(asset, it)
                    }
                } else {
//                    lookUpAndAssignActiveContract(asset)
                }
            }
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
            contractMap[contractNbrModifier] ?: contractService.getContractById(activeContract.id!!)
    }

    private fun lookUpAndAssignActiveContract(asset: AssetDto) {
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

    private fun executeRule(asset: AssetDto, contract: ContractDto) {
        when (asset.assetServiceStatus) {
            AssetServiceStatus.ACTIVE -> executeActiveStatusRule(asset, contract)
            AssetServiceStatus.EXPIRED -> executeExpiredStatusRule(asset, contract)
            AssetServiceStatus.TERMINATED -> executeTerminateStatusRule(asset, contract)
            else -> {
                logger.error("Not a Valid Status: " + asset.assetServiceStatus)
            }
        }
    }

    private fun executeActiveStatusRule(asset: AssetDto, contract: ContractDto) {
        prepareAssetByAssetClassServicesAndContract(
            asset.id!!, contract.id!!
        )
    }

    private fun executeExpiredStatusRule(asset: AssetDto, contract: ContractDto) {
        prepareAssetByAssetClassServicesAndContract(
            asset.id!!, contract.id!!
        )
        if (asset.lastScannedTimeStamp != null && asset.endDate?.isBefore(asset.lastScannedTimeStamp) == true) {
            logger.debug("marking asset for New contract requirement. SubLineEndDate(${asset.endDate}) < ScanDate(${asset.lastScannedTimeStamp}) & Status: ${asset.assetServiceStatus} ItemInstance: ${asset.itemInstance}")
            markEndDateExpired(asset.id)
        }
    }

    private fun executeTerminateStatusRule(asset: AssetDto, contract: ContractDto) {
        prepareAssetByAssetClassServicesAndContract(
            asset.id!!, contract.id!!
        )
        if (asset.lastScannedTimeStamp != null && asset.endDate?.isBefore(asset.lastScannedTimeStamp) == true) {
            logger.debug("marking asset for New contract requirement. SubLineEndDate(${asset.endDate}) < ScanDate(${asset.lastScannedTimeStamp}) & Status: ${asset.assetServiceStatus} ItemInstance: ${asset.itemInstance}")
            markEndDateExpired(asset.id)
        }
    }

    private fun getAssetClassServiceMap(customerNbr: String, assetClass: String): List<String> {
        val assetClassServicesMap = cachingService.getCustomerAssetClassAllServiceCache(customerNbr)
        return if (assetClassServicesMap?.isNotEmpty() == true) {
            return assetClassServicesMap[assetClass]?.map { it.serviceNbr } ?: emptyList()
        } else emptyList()
    }

    private fun prepareAssetByAssetClassServicesAndContract(
        assetId: String, contractId: String
    ) {
        var asset = assetRepository.findById(assetId).orElseThrow { error("Asset doesn't exist") }
        val assetClassServiceMapList =
            getAssetClassServiceMap(asset.customer!!.customerNbr!!, asset.assetClass ?: asset.productId!!.split("-")[0])
        logger.debug("Sync Asset Entitlements & Contract by Asset Class:(ProductId, SerialNbr) : (${asset.productId}, ${asset.serialNbr})")

        val currentEntitlements = asset.entitlements.filter { it.isactive }
        val currentAssetServiceNbrs = currentEntitlements.map { it.serviceNbr }
        logger.info("DDDD: PROCESSING ASSET : ${asset.itemInstance}")
        logger.info("DDDD: HAS ENTITLEMENTS : ${asset.entitlements}")
        logger.info("DDDD: HAS ACTIVE ENTITLEMENTS : $currentEntitlements")
        logger.info("DDDD: STEP 0 EXPECTED MAP SERVICES : $assetClassServiceMapList")
        logger.info("DDDD: STEP 0 INCOMING MAP SERVICES : $currentAssetServiceNbrs")
        if (assetClassServiceMapList.isNullOrEmpty()) {
            logger.info("No Mapping Services found for Asset Class: " + asset.assetClass)
            asset = asset.copy(
                requireContract = false,
                updatedBy = SYSTEM_USER,
                updatedAt = LocalDateTime.now(),
                autoUpdated = true,
                entitlements = mutableSetOf()
            )
        } else {
            var noAvailableContract = false
            if (currentAssetServiceNbrs.isNotEmpty()) {
                val allMapServicesExist = currentAssetServiceNbrs.containsAll(assetClassServiceMapList)
                val updatedEntitlements = if (allMapServicesExist) {
                    logger.info("DDDD: ALL MAP SERVICES PRESENT ON THE ASSET")
                    val additionalServicesInAsset = currentAssetServiceNbrs.minus(assetClassServiceMapList)
                    if (additionalServicesInAsset.isNotEmpty()) {
                        logger.info("DDDD: ADDITIONAL MAP SERVICES PRESENT ON THE ASSET AND ARE BEING REMOVED: $additionalServicesInAsset")
                    }
                    assetClassServiceMapList.map { serviceNbr ->
                        Entitlement(serviceNbr = serviceNbr, assetId = assetId, autoUpdate = true)
                    }.toMutableSet()
                } else {
                    val mappedServices = assetClassServiceMapList.intersect(currentAssetServiceNbrs)
                    val assetClass = asset.assetClass ?: asset.productId!!.split("-")[0]
                    if (mappedServices.isNotEmpty()) {
                        logger.info("DDDD: AT LEAST ONE MAPPED SERVICE PRESENT IN THE ASSET'S SERVICES - MOVING TO BOX 5: $mappedServices")
                        val entitlements = processAlternativeContracts(
                            assetClassServiceMapList,
                            asset.id!!,
                            asset.customer!!.customerNbr!!,
                            asset.itemInstance!!,
                            assetClass
                        )
                        if (entitlements.isEmpty()) {
                            noAvailableContract = true
                        }
                        entitlements
                    } else {
                        logger.info("DDDD: NONE OF THE EXPECTED MAP SERVICES PRESENT ON THE ASSET")
                        if (asset.lastScannedTimeStamp != null
                            && asset.lastScannedTimeStamp!!.isAfter(
                                LocalDate.now().minusDays(assetScannedIntheLastNdays)
                            )
                        ) {
                            logger.info("DDDD: ASSET LAST SCANNED ON : ${asset.lastScannedTimeStamp} : BEFORE DAYS: $assetScannedIntheLastNdays")
                            logger.info("DDDD: MOVING TO BOX 5 LAST SCANNED TIMESTAMP EXISTS: $mappedServices")
                            val entitlements = processAlternativeContracts(
                                assetClassServiceMapList,
                                asset.id!!,
                                asset.customer!!.customerNbr!!,
                                asset.itemInstance!!,
                                assetClass
                            )
                            if (entitlements.isEmpty()) {
                                noAvailableContract = true
                            }
                            entitlements
                        } else {
                            logger.info("DDDD: ASSET LAST TIME SCAN IS NOT QUALIFIED AS RECENT SCAN")
                            mutableSetOf()
                        }
                    }
                }
                asset = asset.copy(
                    requireContract = false,
                    noAvailableContract = noAvailableContract,
                    updatedBy = SYSTEM_USER,
                    updatedAt = LocalDateTime.now(),
                    autoUpdated = true,
                    entitlements = updatedEntitlements
                )
            } else {
                logger.info("No Active Services found on the Asset")
                asset = asset.copy(
                    requireContract = false,
                    updatedBy = SYSTEM_USER,
                    updatedAt = LocalDateTime.now(),
                    autoUpdated = true,
                    entitlements = mutableSetOf()
                )
            }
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
    ): MutableSet<Entitlement> {
        val entitlements = mutableSetOf<Entitlement>()
        assetClassServiceMapList.forEach { serviceNbr ->
            logger.info("EEEE: BOX 5: EVALUATING SERVICE NBR $serviceNbr FOR ASSET CLASS $assetClass")
            val contracts =
                findAlternativeContractsForAssetClassAndService(assetId, customerNbr, serviceNbr, assetClass)
            if (contracts.isEmpty()) {
                entitlements.clear()
                logger.info("EEEE: EXCEPTION - NO CONTRACTS AVAILABLE")
            } else if (contracts.size == 1) {
                val contract = contracts.elementAt(0)
                val id = contract[0].toString()
                val modifier = contract[1].toString()
                val identifier = "$id-$modifier"
                logger.info("EEEE: ONE CONTRACT FOUND. CONTRACT MODIFIER : $identifier")
                val newContract =
                    contractMap[identifier] ?: contractService.getContractById(contract[2].toString())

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
                entitlements.add(Entitlement(serviceNbr = serviceNbr, assetId = assetId, autoUpdate = true))
            } else {
                val contractIdentifiers = contracts.map {
                    "${it[0]}-${it[1]} NUMBER OF ASSETS: ${it[3]}"
                }
                logger.info("EEEE: MULTIPLE CONTRACTS FOUND ${contractIdentifiers} MOVING TO BOX 6")
                val contractDtos = mutableListOf<ContractDto>()
                contracts.forEach { it ->
                    contractDtos.add(
                        contractMap["${it[0]}-${it[1]}"] ?: contractService.getContractById(it[2].toString())
                    )
                }
                val maxAssets = contracts.map {
                    it[3].toString().toInt()
                }.max()
                logger.info("EEEE: MAX ASSETS SIZE IN THE CONTRACTS FOUND: $maxAssets")
                val contractsWithMaxAssets = contracts.filter {
                    it[3].toString().toInt() == maxAssets
                }
                val contractFound = if (contractsWithMaxAssets.size == 1) {
                    logger.info("EEEE: BOX 6 PICKING THE CONTRACT WITH MAX ASSETS")
                    contractMap["${contractsWithMaxAssets.first()[0]}-${contractsWithMaxAssets.first()[1]}"]
                        ?: contractService.getContractById(contractsWithMaxAssets.first()[2].toString())
                } else {
                    logger.info("EEEE: BOX 6 PICKING THE HIGHEST CONTRACT NUMBER")
                    val contractByHigherNumber = contractsWithMaxAssets.maxBy { it ->
                        it[0].toString().toInt()
                    }
                    contractMap["${contractByHigherNumber!![0]}-${contractByHigherNumber[1]}"]
                        ?: contractService.getContractById(contractByHigherNumber[2].toString())
                }
                val identifier = "${contractFound!!.contractNbr}-${contractFound.contractModifier}"
                logger.info("EEEE: BOX 6 CONTRACT CHOSEN: $identifier")
                val updatedAssetList = contractFound.assets + listOf(
                    AssetDto(
                        id = assetId,
                        contracts = listOf(contractFound),
                        itemInstance = assetItemInstance,
                        assetServiceStatus = AssetServiceStatus.ACTIVE,
                        startDate = LocalDate.now(),
                        endDate = LocalDate.now().plusYears(1)
                    )
                )
                contractMap[identifier] = contractFound.copy(assets = updatedAssetList, assetUpdated = true)
                entitlements.add(Entitlement(serviceNbr = serviceNbr, assetId = assetId, autoUpdate = true))
            }
        }
        return entitlements
    }

    private fun prepareAssetForWarrantyContract(
        assetId: String
    ) {
        var asset = assetRepository.findById(assetId).orElseThrow { error("Asset doesn't exist") }
        val entitlementNumbers = entitlementRepository.findServiceNbrByAssetIds(listOf(assetId))
        logger.info("CCCC: PROCESSING WARRANTY CONTRACT: ENTITLEMENT NUMBERS: $entitlementNumbers")
        val entitlements = entitlementNumbers.map {
            val e = entitlementRepository.findOneByAssetAndServiceNbr(assetId, it)
            if (e.isPresent)
                Entitlement(
                    serviceNbr = e.get().serviceNbr,
                    assetId = assetId,
                    serviceCategory = e.get().serviceCategory
                )
            else null
        }.filterNotNull()
        logger.info("CCCC: PROCESSING WARRANTY CONTRACT: ENTITLEMENTS: $entitlements")

        asset = asset.copy(
            requireContract = false,
            updatedBy = SYSTEM_USER,
            updatedAt = LocalDateTime.now(),
            entitlements = entitlements.toMutableSet()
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

    override fun performScannedLocationAudit(
        assetId: String, scannedLatitude: String, scannedLongitude: String, modifiedBy: String, scanTimeStamp: LocalDate
    ): GeoTagScanProcessingStatus {
        val asset: Asset = assetRepository.findById(assetId).get()
        val processingStatus =
        if (asset.site != null && (asset.site.latitude.isNullOrBlank() || asset.site.longitude.isNullOrBlank())) {
            logger.info("Site Geotag Missing. Site Id: " + asset.site.ncrSiteId)
            GeoTagScanProcessingStatus.SiteGeoTagMissing
        }

        else if (asset.site != null && isScanGeotagWithinPrescribedGeotag(
                asset.site.latitude!!, asset.site.longitude!!, scannedLatitude, scannedLongitude
            )
        ) {
            logger.info("Scan Within Range of the Asset's existing site")
            assetService.updateLocation(
                assetId, LocationUpdateData(
                    autoMoved = asset.autoMoved,
                    newSite = asset.site,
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
                assetService.updateLocation(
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
        val diffDistance = haversineDistance(
            siteLatitude.toDouble(), siteLongitude.toDouble(), scannedLatitude.toDouble(), scannedLongitude.toDouble()
        )
        return diffDistance <= validAddressRadius.toDouble()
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
        return customerSiteList?.filter { !it.latitude.isNullOrBlank() && !it.longitude.isNullOrBlank() }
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

}