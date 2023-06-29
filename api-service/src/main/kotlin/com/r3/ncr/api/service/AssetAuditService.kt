package com.r3.ncr.api.service

import com.r3.ncr.api.client.dto.toAssetData
import com.r3.ncr.api.extensions.isNullOrEmpty
import com.r3.ncr.api.extensions.readInstanceProperty
import com.r3.ncr.api.model.*
import com.r3.ncr.api.model.enum.MandatoryAssetAttribute
import com.r3.ncr.api.repository.*
import com.r3.ncr.api.service.support.CachingService
import com.r3.ncr.cordapp.flows.equalsIgnoreOrder
import com.r3.ncr.cordapp.states.asset.AssetServiceStatus
import com.r3.ncr.cordapp.states.contract.ContractStatus
import org.slf4j.Logger
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Value
import org.springframework.scheduling.annotation.Scheduled
import org.springframework.stereotype.Service
import kotlin.math.*

interface AssetAuditService {
    fun auditAsset(assetId: String)
    fun auditAllAsset(): List<String>?
    fun performScannedLocationAudit(assetId: String, scannedLatitude: String, scannedLongitude: String)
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

    companion object {
        val logger: Logger = LoggerFactory.getLogger(this::class.java)
    }

    /**
     * Scheduled Job to Audit the Asset for cases such as missing data, geocode mismatch, entitlements mismatch
     * frequency could be once in midnight
     */
    @Scheduled(cron = "0 0 2 * * *")
    override fun auditAllAsset(): List<String> {
        logger.info("Audit Asset Scheduler started")
        val t = System.currentTimeMillis()
        val assetIds = assetRepository.listAllScanProcessingPending()
        assetIds.forEach {
            auditAsset(it)
        }
        logger.info("Audit Asset Scheduler completed for Asset Count: ${assetIds.size} in " + (System.currentTimeMillis() - t) + " ms")
        return assetIds
    }

    override fun auditAsset(assetId: String) {
        performMissingDataAudit(assetId)
        val contractAssets = findActiveContractByAssetOrAssetClass(assetId)
        if (contractAssets != null) {
            //If Contract is not directly associated to Asset and from same asset Class and then add Asset to this Contract
            if (contractAssets.assetId != null && contractAssets.assetId != assetId && contractAssets.contractId != null) {
                val activeContract = contractRepository.findByContractId(contractAssets.contractId)
                val asset = assetRepository.findById(assetId)
                activeContract!!.assets.add(
                    ContractAssets(
                        assetId = assetId,
                        contractId = contractAssets.contractId,
                        itemInstanceNbr = asset.get().itemInstance,
                        status = AssetServiceStatus.ACTIVE,
                        endDate = contractAssets.endDate,
                        recent = true
                    )
                )

                val assetClassServiceMapList = getAssetClassServiceMap(assetId)
                syncAssetServicesByAssetClassServices(assetId, assetClassServiceMapList)
                contractService.onLedgerContractCreateUpdate(activeContract.id!!, activeContract)
            } else {
                executeRule(contractAssets)
            }
        } else {
            markAssetForNewContractRequirement(assetId)
        }
        assetRepository.markScanProcessed(listOf(assetId))
    }

    // Method to Find Active Contract record for a given assetId or asset-class of that assetId
    private fun findActiveContractByAssetOrAssetClass(assetId: String): ContractAssets? {
        val asset = assetRepository.findById(assetId).orElseThrow {
            error("No such Asset exist")
        }
        return if (!asset.customer?.id.isNullOrBlank() && !asset.assetClass.isNullOrBlank()) {
            var contractAssets = contractAssetsRepository.findFirstByAssetAndStatus(
                assetId,
                asset.customer!!.id!!,
                ContractStatus.ACTIVE
            ).firstOrNull()

            if (contractAssets == null) {
                contractAssets = contractAssetsRepository.findContractByAssetClassAndStatus(
                    asset.assetClass!!, asset.customer.id!!, ContractStatus.ACTIVE
                ).firstOrNull()

                if (contractAssets == null) {
                    contractAssets = contractAssetsRepository.findFirstByCustomerIdAndStatus(
                        asset.customer.id, ContractStatus.ACTIVE
                    ).firstOrNull()
                }
            }
            contractAssets
        } else {
            throw IllegalStateException("No Customer or AssetClass associated to Asset")
        }
    }

    private fun markAssetForNewContractRequirement(assetId: String) {
        assetRepository.updateContractRequirement(assetId, true)
    }

    private fun executeRule(contractAssets: ContractAssets) {
        when (contractAssets.status) {
            AssetServiceStatus.ACTIVE -> executeActiveStatusRule(contractAssets)
            AssetServiceStatus.EXPIRED -> TODO("")
            AssetServiceStatus.TERMINATED -> TODO("executeTerminatedStatusRule")
            AssetServiceStatus.HOLD -> TODO("executeHoldStatusRule")
            else -> {
                logger.error("Not a Valid Status")
            }
        }
    }

    private fun executeActiveStatusRule(contractAssets: ContractAssets) {
        val assetClassServiceMapList = getAssetClassServiceMap(contractAssets.assetId!!)
        syncAssetServicesByAssetClassServices(contractAssets.assetId, assetClassServiceMapList)
        syncContractServicesByAssetServices(contractAssets.contractId!!)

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

    private fun syncAssetServicesByAssetClassServices(
        assetId: String, assetClassServiceMapList: List<String>
    ) {
        val assetOptional = assetRepository.findById(assetId)
        if (assetOptional.isPresent) {
            val asset = assetOptional.get()
            val entitlements: MutableSet<Entitlement> = mutableSetOf()
            assetClassServiceMapList.forEach { serviceNbr ->
                entitlements.add(
                    Entitlement(
                        serviceNbr = serviceNbr,
                        assetId = assetId,
                        autoUpdate = true
                    )
                )
            }
            val modifiedAsset = asset.copy(
                entitlements = entitlements, autoUpdated = true
            )
            assetService.onLedgerAssetCreateUpdate(modifiedAsset.toAssetData(), modifiedAsset, modifiedAsset.id!!)
        }
    }

    // Sync up Contract Services with Assets service
    private fun syncContractServicesByAssetServices(contractId: String) {
        val contract = contractRepository.findByContractId(contractId)
        val serviceList = entitlementRepository.findServiceNbrByAssetIds(contract!!.assets.mapNotNull { it.assetId })
        contractService.onLedgerContractCreateUpdate(
            contractId, contract.copy(
                entitlements = serviceList.map { serviceNbr ->
                    Entitlement(
                        contractId = contractId,
                        serviceNbr = serviceNbr,
                        autoUpdate = true,
                        recent = true
                    )
                }.toMutableSet()
            )
        )
    }

    // To check whether assetService equals to AssetClass Services
    private fun validateAssetServicesByAssetClassServices(
        assetId: String, assetClassServiceList: List<String>
    ): Boolean {
        val asset = assetRepository.findById(assetId).get()
        return if (assetClassServiceList.isNotEmpty()) {
            asset.entitlements.map { it.serviceNbr } equalsIgnoreOrder assetClassServiceList
        } else {
            logger.info("No Services configured for Asset Class")
            false
        }
    }

    private fun checkClassAssetsFallsInSameContract(contractAssets: ContractAssets): Boolean {
        val asset = assetRepository.findById(contractAssets.assetId).get()
        val assetIdList = assetRepository.findAssetIdByAssetClass(asset.assetClass!!)
        return contractAssetsRepository.findAssetIdByContractId(contractAssets.contractId!!)?.let {
            (assetIdList!! - it.toSet()).isNotEmpty()
        } ?: false
    }

    private fun autoAddRemoveAssetServiceSingleAsset(assetId: String) {
        val assetOptional = assetRepository.findById(assetId)
        if (assetOptional.isPresent) {
            val asset = assetOptional.get()
            if (asset.customer?.customerNbr != null && asset.assetClass != null) {
                val assetClassServiceMapList = assetClassServiceMapRepository.findByCustomerNbrAndAssetClass(
                    asset.customer.customerNbr, asset.assetClass
                )

                val entitlements: MutableSet<Entitlement> = mutableSetOf()
                assetClassServiceMapList?.forEach { assetClassServiceMap ->
                    entitlements.add(
                        Entitlement(
                            serviceNbr = assetClassServiceMap.serviceId,
                            serviceDesc = assetClassServiceMap.serviceDescription,
                            assetId = assetId,
                            autoUpdate = true
                        )
                    )
                }
                val modifiedAsset = asset.copy(
                    entitlements = entitlements, autoUpdated = true
                )

                assetService.onLedgerAssetCreateUpdate(modifiedAsset.toAssetData(), modifiedAsset, modifiedAsset.id!!)
            }
        }
    }

    private fun auditActiveContractExistence(assetId: String) {
        val assetOptional = assetRepository.findById(assetId)
        if (assetOptional.isPresent) {
            val asset = assetOptional.get()
            if (asset.latestActiveContract == null || asset.latestActiveContract.status != ContractStatus.ACTIVE) {
                assetRepository.updateContractRequirement(assetId, true)
            }
        }
    }

    private fun performEntitlementsMismatchAudit(assetId: String) {
        val asset: Asset = assetRepository.findById(assetId).get()
        if (asset.latestActiveContract != null) {
            val assetServices = asset.entitlements.map { it.serviceNbr }.toList()
            val contractIds = listOf<String>(asset.latestActiveContract.id!!)
            val contractList: List<Contract>? = contractRepository.findByIdIn(contractIds)
            val mismatchedContract: MutableList<String> = mutableListOf()
            contractList?.forEach { contract ->
                val contractNbr = contract.contractNbr
                val contractServices = contract.entitlements.map { it.serviceNbr }.toList()
                if (!(assetServices equalsIgnoreOrder contractServices)) {
                    mismatchedContract.add(contractNbr!!)
                    logger.info("contractNbr: $contractNbr contractServices: $contractServices, assetServices: $assetServices mismatched")
                }
            }

            if (mismatchedContract.isNotEmpty()) {
                assetRepository.setServiceMismatchAndContractAndActionRequired(
                    assetId, mismatchedContract.joinToString(separator = ","),
                    serviceMismatched = true,
                    actionRequired = true
                )
            }
        }
    }

    override fun performScannedLocationAudit(assetId: String, scannedLatitude: String, scannedLongitude: String) {
        val asset: Asset = assetRepository.findById(assetId).get()

        if (asset.site != null && (asset.site.latitude.isNullOrBlank() || asset.site.longitude.isNullOrBlank())) {
            assetRepository.setLocationMismatchAndActionRequired(
                assetId,
                locationMismatched = true,
                actionRequired = true
            )
        }

        if (asset.site != null && isScanGeotagMatchesSiteGeotag(
                asset.site.latitude!!,
                asset.site.longitude!!,
                scannedLatitude,
                scannedLongitude
            )
        ) {
            assetRepository.markScannedLocationValidness(assetId)
        } else {
            val site = findCustomerSiteInScannedRange(
                asset.customer!!,
                scannedLatitude,
                scannedLongitude
            ) //Check if any matching site exist from existing Customer Site's
            if (site != null) {
                assetService.autoMoveAsset(assetId, site) //Auto Moved to New Site
            } else {
                validateUpdateNewScannedLocation(asset, scannedLatitude, scannedLongitude)
            }
        }
    }

    private fun isScanGeotagMatchesSiteGeotag(
        siteLatitude: String,
        siteLongitude: String,
        scannedLatitude: String,
        scannedLongitude: String
    ): Boolean {
        val diffDistance = haversineDistance(
            siteLatitude.toDouble(),
            siteLongitude.toDouble(),
            scannedLatitude.toDouble(),
            scannedLongitude.toDouble()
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
        customer: Customer,
        scannedLatitude: String,
        scannedLongitude: String
    ): Site? {
        val customerSiteList = cachingService.getCustomerSiteCache(customer.customerNbr!!)
        return customerSiteList?.filter { !it.latitude.isNullOrBlank() && !it.longitude.isNullOrBlank() }
            ?.firstOrNull { siteRecord ->
                isScanGeotagMatchesSiteGeotag(
                    siteRecord.latitude!!,
                    siteRecord.longitude!!,
                    scannedLatitude,
                    scannedLongitude
                )
            }?.let { siteRecord ->
                siteRepository.findByNcrSiteId(siteRecord.siteNbr)
            }
    }

    private fun performMissingDataAudit(assetId: String) {
        val asset: Asset = assetRepository.findById(assetId).get()
        val missingAttribute: MutableList<String> = mutableListOf()
        for (attribute in MandatoryAssetAttribute.values().toList()) {
            val propertyValue: Any? = readInstanceProperty(asset, attribute.entityProperty)

            if (propertyValue == null) {
                missingAttribute.add(attribute.name)
            } else if (propertyValue is String) {
                if (propertyValue.isBlank()) missingAttribute.add(attribute.name)
            }
        }

        if (missingAttribute.isNotEmpty()) {
            assetRepository.setMissingAttributeAndActionRequired(
                assetId,
                missingAttribute.joinToString(separator = ","),
                true
            )
        }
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