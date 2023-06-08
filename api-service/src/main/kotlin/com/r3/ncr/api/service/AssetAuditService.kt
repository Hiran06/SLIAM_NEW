package com.r3.ncr.api.service

import com.r3.ncr.api.extensions.readInstanceProperty
import com.r3.ncr.api.model.Asset
import com.r3.ncr.api.model.Contract
import com.r3.ncr.api.model.Customer
import com.r3.ncr.api.model.Site
import com.r3.ncr.api.model.enum.MandatoryAssetAttribute
import com.r3.ncr.api.repository.AssetRepository
import com.r3.ncr.api.repository.ContractRepository
import com.r3.ncr.api.repository.SiteRepository
import com.r3.ncr.api.service.support.CachingService
import com.r3.ncr.cordapp.flows.equalsIgnoreOrder
import org.slf4j.Logger
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Value
import org.springframework.stereotype.Service
import kotlin.math.*

interface AssetAuditService {

    fun auditAllAsset(): List<String>?
    fun auditSingleAsset(assetId: String): String
    fun performScannedLocationAudit(assetId: String, scannedLatitude: String, scannedLongitude: String)
}

@Service
class AssetAuditServiceImpl(
    private val assetRepository: AssetRepository,
    private val siteRepository: SiteRepository,
    private val contractRepository: ContractRepository,
    private val cachingService: CachingService,
    private val assetService: AssetService,
    @Value("\${valid-address-radius}") val validAddressRadius: String
) : AssetAuditService {

    companion object {
        val logger: Logger = LoggerFactory.getLogger(AssetAuditServiceImpl::class.java)
    }

    /**
     * Scheduled Job to Audit the Asset for cases such as missing data, geocode mismatch, entitlements mismatch
     * frequency could be once in midnight
     */
    //@Scheduled(cron = "0 */10 * * * *")
    override fun auditAllAsset(): List<String> {
        logger.info("Audit Asset Scheduler started")
        val t = System.currentTimeMillis()
        val assetIds = assetRepository.listAllActiveAssetId()
        assetIds.forEach {
            auditSingleAsset(it)
        }
        logger.info("Audit Asset Scheduler completed for Asset Count: ${assetIds.size} in " + (System.currentTimeMillis() - t) + " ms")
        return assetIds
    }

    override fun auditSingleAsset(assetId: String): String {
        performMissingDataAudit(assetId)
        performEntitlementsMismatchAudit(assetId)
        return assetId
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

        if(asset.site != null && (asset.site.latitude.isNullOrBlank() || asset.site.longitude.isNullOrBlank())){
            assetRepository.setLocationMismatchAndActionRequired(assetId, locationMismatched = true, actionRequired = true)
        }

        if (asset.site != null && isScanGeotagMatchesSiteGeotag(asset.site.latitude!!, asset.site.longitude!!, scannedLatitude, scannedLongitude)) {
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
        return customerSiteList?.filter { !it.latitude.isNullOrBlank() && !it.longitude.isNullOrBlank() }?.firstOrNull { siteRecord ->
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