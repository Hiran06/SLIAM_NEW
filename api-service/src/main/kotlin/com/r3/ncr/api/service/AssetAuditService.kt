package com.r3.ncr.api.service

import com.r3.ncr.api.client.dto.toAssetData
import com.r3.ncr.api.config.SYSTEM_USER
import com.r3.ncr.api.dto.toContractDto
import com.r3.ncr.api.extensions.formatMessage
import com.r3.ncr.api.extensions.isNullOrEmpty
import com.r3.ncr.api.extensions.readInstanceProperty
import com.r3.ncr.api.model.*
import com.r3.ncr.api.model.enum.MandatoryAssetAttribute
import com.r3.ncr.api.repository.*
import com.r3.ncr.api.service.support.CachingService
import com.r3.ncr.cordapp.flows.equalsIgnoreOrder
import com.r3.ncr.cordapp.states.asset.AssetLocationVerificationStatus
import com.r3.ncr.cordapp.states.asset.AssetServiceStatus
import com.r3.ncr.cordapp.states.contract.ContractStatus
import org.slf4j.Logger
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Value
import org.springframework.scheduling.annotation.Scheduled
import org.springframework.stereotype.Service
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
}

enum class GeoTagScanProcessingStatus {
    SiteGeoTagMissing, GeotagVerifiedSite, AutoMoved, UnknownLocationScanned
}

@Service
class AssetAuditServiceImpl(
    private val contractService: ContractService,
    private val assetClassServiceMapRepository: AssetClassServiceMapRepository,
    private val contractAssetsRepository: ContractAssetsRepository,
    private val assetRepository: AssetRepository,
    private val siteRepository: SiteRepository,
    private val contractRepository: ContractRepository,
    private val cachingService: CachingService,
    private val assetService: AssetService,
    private val entitlementRepository: EntitlementRepository,
    @Value("\${valid-address-radius}") val validAddressRadius: String
) : AssetAuditService {
    val logger: Logger = LoggerFactory.getLogger(this::class.java)
    private var auditingLock: ReentrantLock = ReentrantLock()

    /**
     * Scheduled Job to Audit the Asset for cases such as missing data, geocode mismatch, entitlements mismatch
     * frequency could be once in midnight
     */
    @Scheduled(cron = "0 0 2 * * *")
    override fun auditAssets(): List<String> {
        val isLockAcquired = auditingLock.tryLock(2, TimeUnit.HOURS)
        if (isLockAcquired) {
            try {
                val scanProcessPendingAssetIds = assetRepository.listAllScanProcessingPending()
                executeAssetsAutomationRule(scanProcessPendingAssetIds)

                val contractRequiredAssetIds = assetRepository.listAllContractRequiredAsset()
                executeAssetsAutomationRule(contractRequiredAssetIds)
            } catch (e: Exception) {
                logger.error("Error while auditing assets", e)
            } finally {
                auditingLock.unlock()
            }
        } else {
            logger.info("Another Thread already performing the Auditing Job for Asset")
        }
        return emptyList()
    }

    private fun executeAssetsAutomationRule(assetIds: List<String>) {
        val t = System.currentTimeMillis()
        try {
            val tAssetIds = mutableListOf<String>()
            assetIds.forEachIndexed { i, assetId ->
                try {
                    if (i > 0 && i % 20 == 0) {
                        assetRepository.markScanProcessed(tAssetIds)
                        tAssetIds.clear()
                        logger.info("Avg Time(s) taken to audit a Asset. " + ((System.currentTimeMillis() - t) / (1000 * i)))
                        System.gc()
                    }
                    auditAsset(assetId)
                    tAssetIds.add(assetId)
                } catch (e: Exception) {
                    logger.error("Failed to audit asset " + e.formatMessage())
                } finally {
                    if (tAssetIds.isNotEmpty()) {
                        assetRepository.markScanProcessed(tAssetIds)
                        tAssetIds.clear()
                    }
                    System.gc()
                }
            }
            logger.info("Audit Asset Scheduler completed for Asset Count: ${assetIds.size} in " + (System.currentTimeMillis() - t) + " ms")
        } catch (e: Exception) {
            logger.error("Error while auditing assets", e)
        }
    }

    private fun auditAsset(assetId: String): String {
        try {
            logger.info("Asset Auditing started. Asset Id: $assetId")
            val activeContractId = findOrResolveActiveContract(assetId)
            if (!activeContractId.isNullOrBlank()) {
                val contractAssets = contractAssetsRepository.findByAssetAndContractAndStatus(
                    activeContractId!!, ContractStatus.ACTIVE, assetId
                ).firstOrNull()
                if (contractAssets?.status != null) {
                    executeRule(contractAssets)
                } else {
                    logger.warn("No ContractAsset detected(AssetId, ContractId) : ($assetId, $activeContractId)")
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
    private fun findOrResolveActiveContract(assetId: String): String? {
        val asset = assetService.getAssetById(assetId)

        if (!asset.customer?.id.isNullOrBlank() && !asset.assetClass.isNullOrBlank()) {
            var activeContract = asset.contracts.firstOrNull { it.status == ContractStatus.ACTIVE }

            if (activeContract == null || activeContract.id.isNullOrBlank()) { //If No direct active contract exist then find Any Active Contract under same asset class
                logger.info("No direct Active Contract AssetId: $assetId Trying to find any Active contract by AssetClass")
                var contractAssets = contractAssetsRepository.findContractByAssetClassAndStatus(
                    asset.assetClass!!, asset.customer!!.id!!, ContractStatus.ACTIVE
                ).firstOrNull()

                if (contractAssets == null) { // If No Contract exist for the asset class, then Find Any of the Active Contract available to this Customer
                    contractAssets = contractAssetsRepository.findFirstByCustomerIdAndStatus(
                        asset.customer.id!!, ContractStatus.ACTIVE
                    ).firstOrNull()
                }

                //If Contract is not directly associated to Asset and from same asset Class and then add Asset to this Contract
                if (contractAssets?.assetId != null && contractAssets.assetId != assetId) {
                    val assetClassServiceMapList = getAssetClassServiceMap(assetId)
                    syncAssetByAssetClassServicesAndContract(
                        assetId, contractAssets.contractId!!, assetClassServiceMapList
                    )

                    val newActiveContract = contractRepository.findByContractId(contractAssets.contractId!!)
                    if (newActiveContract != null) {
                        val assetSet = newActiveContract.assets
                        assetSet.add(
                            ContractAssets(
                                assetId = assetId,
                                contractId = contractAssets.contractId,
                                itemInstanceNbr = asset.itemInstance,
                                status = AssetServiceStatus.ACTIVE,
                                endDate = contractAssets.endDate,
                                recent = true
                            )
                        )
                        contractService.onLedgerContractCreateUpdate(
                            newActiveContract.copy(
                                assets = assetSet
                            )
                        )
                        activeContract = newActiveContract.toContractDto()
                    }
                } else {
                    markAssetForNewContractRequirement(assetId)
                }
            }
            return activeContract?.id
        } else {
            throw IllegalStateException("No Customer or AssetClass associated to Asset")
        }
    }

    private fun markAssetForNewContractRequirement(assetId: String) {
        assetRepository.updateContractRequirement(assetId, true)
    }

    private fun executeRule(contractAsset: ContractAssets) {
        when (contractAsset.status) {
            AssetServiceStatus.ACTIVE -> executeActiveStatusRule(contractAsset)
            AssetServiceStatus.EXPIRED -> executeExpiredStatusRule(contractAsset)
            AssetServiceStatus.TERMINATED -> executeTerminateStatusRule(contractAsset)
            else -> {
                logger.error("Not a Valid Status: " + contractAsset.status)
            }
        }
    }

    private fun executeActiveStatusRule(contractAssets: ContractAssets) {
        val assetClassServiceMapList = getAssetClassServiceMap(contractAssets.assetId!!)
        syncAssetByAssetClassServicesAndContract(
            contractAssets.assetId, contractAssets.contractId!!, assetClassServiceMapList
        )
        syncContractServicesByAssetClassServices(contractAssets.contractId)
    }

    private fun executeExpiredStatusRule(contractAssets: ContractAssets) {
        val asset = assetService.getAssetById(contractAssets.assetId!!)
        if (asset.lastScannedTimeStamp != null && contractAssets.endDate?.isBefore(asset.lastScannedTimeStamp) == true) {
            logger.info("marking asset for New contract requirement. SubLineEndDate(${contractAssets.endDate}) < ScanDate(${asset.lastScannedTimeStamp}) & Status: ${contractAssets.status} ItemInstance: ${asset.itemInstance}")
            markAssetForNewContractRequirement(contractAssets.assetId)
        }
        val assetClassServiceMapList = getAssetClassServiceMap(contractAssets.assetId)
        syncAssetByAssetClassServicesAndContract(
            contractAssets.assetId, contractAssets.contractId!!, assetClassServiceMapList
        )
        syncContractServicesByAssetClassServices(contractAssets.contractId!!)
    }

    private fun executeTerminateStatusRule(contractAssets: ContractAssets) {
        val asset = assetService.getAssetById(contractAssets.assetId!!)
        if (asset.lastScannedTimeStamp != null && contractAssets.endDate?.isBefore(asset.lastScannedTimeStamp) == true) {
            logger.info("marking asset for New contract requirement. SubLineEndDate(${contractAssets.endDate}) < ScanDate(${asset.lastScannedTimeStamp}) & Status: ${contractAssets.status} ItemInstance: ${asset.itemInstance}")
            markAssetForNewContractRequirement(contractAssets.assetId)
        }
        val assetClassServiceMapList = getAssetClassServiceMap(contractAssets.assetId)
        syncAssetByAssetClassServicesAndContract(
            contractAssets.assetId, contractAssets.contractId!!, assetClassServiceMapList
        )
        syncContractServicesByAssetClassServices(contractAssets.contractId!!)
    }

    private fun getAssetClassServiceMap(assetId: String): List<String> {
        val asset = assetRepository.findById(assetId).get()
        return if (asset.customer?.customerNbr != null && asset.assetClass != null) {
            val serviceList = assetClassServiceMapRepository.findByCustomerNbrAndAssetClass(
                asset.customer.customerNbr, asset.assetClass
            )
            if (!serviceList.isNullOrEmpty()) {
                serviceList!!.mapNotNull { it.serviceId }
            } else emptyList()
        } else emptyList()
    }

    private fun syncAssetByAssetClassServicesAndContract(
        assetId: String, contractId: String, assetClassServiceMapList: List<String>
    ) {
        val asset = assetRepository.findById(assetId).orElseThrow { error("Asset doesn't exist") }
        logger.info("Sync Asset Entitlements & Contract by Asset Class:(ProductId, SerialNbr) : (${asset.productId}, ${asset.serialNbr})")
        val contract = if (contractId != asset.latestActiveContract?.id) {
            contractRepository.findById(contractId)
                .orElseThrow { error("Contract doesn't exist. ContractId: $contractId") }
        } else asset.latestActiveContract

        var modifiedAsset = asset.copy(
            updatedBy = SYSTEM_USER,
            updatedAt = LocalDateTime.now(),
            latestActiveContract = contract,
            autoUpdated = true,
            requireContract = false
        )

        if (!assetClassServiceMapList.isNullOrEmpty()) {
            modifiedAsset = modifiedAsset.copy(
                entitlements = assetClassServiceMapList.map { serviceNbr ->
                    Entitlement(
                        serviceNbr = serviceNbr, assetId = assetId, autoUpdate = true
                    )
                }.toMutableSet()
            )
        } else {
            logger.warn("No Services found for Asset Class: " + asset.assetClass)
        }
        assetService.onLedgerAssetCreateUpdate(
            modifiedAsset.toAssetData(
                isServiceUpdate = true, isContractUpdate = true
            ), modifiedAsset
        )
    }

    // Sync up Contract Services with Assets service
    private fun syncContractServicesByAssetClassServices(contractId: String) {
        val contract = contractRepository.findByContractId(contractId)
        val serviceList = entitlementRepository.findServiceNbrByAssetIds(contract!!.assets.mapNotNull { it.assetId })
        contractService.onLedgerContractCreateUpdate(
            contract.copy(
                entitlements = serviceList.map { serviceNbr ->
                    Entitlement(
                        contractId = contractId, serviceNbr = serviceNbr, autoUpdate = true, recent = true
                    )
                }.toMutableSet()
            )
        )
    }

    private fun performActionRequiredAudit(assetId: String) {
        try {
            performMissingDataAudit(assetId)
            val asset: Asset = assetRepository.findById(assetId).get()
            //ActionRequired cases: missing Attribute, new location scanned, require Contract
            val actionRequired =
                !(asset.missingAttributes.isNullOrBlank() && !asset.newLocationScan && !asset.requireContract)
            assetRepository.updateActionRequired(assetId, actionRequired)
        } catch (e: Exception) {
            logger.error("something went wrong for performActionRequiredAudit. AssetId: $assetId")
        }
    }

    private fun performServiceMismatchCheck(asset: Asset) {
        if (asset.latestActiveContract != null) {
            val assetServices = asset.entitlements.map { it.serviceNbr }.toList().distinct()
            val mismatchedContract: MutableList<String> = mutableListOf()
            val contractNbr = asset.latestActiveContract.contractNbr
            val contractServices = asset.latestActiveContract.entitlements.map { it.serviceNbr }.toList().distinct()
            if (!(assetServices equalsIgnoreOrder contractServices)) {
                mismatchedContract.add(contractNbr!!)
                logger.info("contractNbr: $contractNbr contractServices: $contractServices, assetServices: $assetServices mismatched")
            }

            if (mismatchedContract.isNotEmpty()) {
                assetRepository.setServiceMismatchAndContractAndActionRequired(
                    asset.id!!,
                    mismatchedContract.joinToString(separator = ","),
                    serviceMismatched = true,
                    actionRequired = true
                )
            }
        }
    }

    override fun performScannedLocationAudit(
        assetId: String, scannedLatitude: String, scannedLongitude: String, modifiedBy: String, scanTimeStamp: LocalDate
    ): GeoTagScanProcessingStatus {
        val asset: Asset = assetRepository.findById(assetId).get()
        val processingStatus: GeoTagScanProcessingStatus
        if (asset.site != null && (asset.site.latitude.isNullOrBlank() || asset.site.longitude.isNullOrBlank())) {
            logger.info("Site Geotag Missing. Site Id: " + asset.site.ncrSiteId)
            GeoTagScanProcessingStatus.SiteGeoTagMissing
        }

        if (asset.site != null && isScanGeotagWithinPrescribedGeotag(
                asset.site.latitude!!, asset.site.longitude!!, scannedLatitude, scannedLongitude
            )
        ) {
            if (asset.scanLatitude != null && asset.scanLongitude != null && isScanGeotagWithinPrescribedGeotag(
                    asset.scanLatitude, asset.scanLongitude, scannedLatitude, scannedLongitude
                )
            ) {
                assetService.updateLocation(
                    assetId, LocationUpdateData(
                        autoMoved = false,
                        newSite = asset.site,
                        modifiedBy = modifiedBy,
                        scanLatitude = scannedLatitude,
                        scanLongitude = scannedLongitude,
                        scanTimeStamp = scanTimeStamp,
                        locationVerificationStatus = AssetLocationVerificationStatus.Verified
                    )
                ) //Verify Location on same Consecutive scan of LocationGeotag
            }
            processingStatus = GeoTagScanProcessingStatus.GeotagVerifiedSite
        } else {
            val site = findCustomerSiteInScannedRange(
                asset.customer!!, scannedLatitude, scannedLongitude
            ) //Check if any matching site exist from existing Customer Site's
            processingStatus = if (site != null) {
                assetService.updateLocation(
                    assetId, LocationUpdateData(
                        autoMoved = true,
                        newSite = site,
                        modifiedBy = modifiedBy,
                        scanLatitude = scannedLatitude,
                        scanLongitude = scannedLongitude,
                        scanTimeStamp = scanTimeStamp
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
            if (diffDistance > validAddressRadius.toDouble()) { //2nd unknown scan is close to 1st known location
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

    private fun performMissingDataAudit(assetId: String) {
        val asset = assetService.getAssetById(assetId)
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
            val serviceCount = assetClassServiceMapRepository.countByCustomerNbrAndAssetClass(
                asset.customer!!.customerNbr!!, asset.assetClass!!
            )
            if (serviceCount == 0) {
                missingAttribute.add("NoServicesInAssetClassMapping")
            }
        }

        if (asset.site?.geotag.isNullOrEmpty() || asset.site?.geotag?.size != 2) {
            missingAttribute.add("SiteLatitudeOrLongitudeMissing")
        }

        assetRepository.setMissingAttributeAndActionRequired(
            assetId, missingAttribute.joinToString(separator = ","), missingAttribute.isNotEmpty()
        )
    }

    /**
     * Haversine formula used to get distances between two points on a sphere from their longitudes and latitudes.
     * @return Distance in kilometer s
     */
    private fun haversineDistance(sourceLat: Double, sourceLong: Double, destLat: Double, destLong: Double): Double {
        val earthRadiusKm = 6372.8
        val dLat = Math.toRadians(destLat - sourceLat);
        val dLon = Math.toRadians(destLong - destLong);
        val originLat = Math.toRadians(sourceLat);
        val destinationLat = Math.toRadians(destLat);

        val a =
            sin(dLat / 2).pow(2.toDouble()) + sin(dLon / 2).pow(2.toDouble()) * cos(originLat) * cos(destinationLat);
        val c = 2 * asin(sqrt(a));
        return earthRadiusKm * c;
    }

}