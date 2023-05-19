package com.r3.ncr.api.service

import com.r3.ncr.api.extensions.readInstanceProperty
import com.r3.ncr.api.model.Asset
import com.r3.ncr.api.model.Contract
import com.r3.ncr.api.model.enum.MandatoryAssetAttribute
import com.r3.ncr.api.model.enum.SiteStatus
import com.r3.ncr.api.repository.AssetRepository
import com.r3.ncr.api.repository.ContractRepository
import com.r3.ncr.api.repository.SiteRepository
import com.r3.ncr.cordapp.flows.equalsIgnoreOrder
import org.slf4j.Logger
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Value
import org.springframework.stereotype.Service

interface AssetAuditService {

    fun auditAllAsset() : List<String>?

    fun auditSingleAsset(assetId: String): String

}

@Service
class AssetAuditServiceImpl(
    private val assetRepository: AssetRepository,
    private val siteRepository: SiteRepository,
    private val contractRepository: ContractRepository,
    private val outboundApiService: OutboundApiService,
    @Value("\${valid-address-radius}") val permissibleAddressRadius: String) : AssetAuditService{

    companion object {
        val logger: Logger = LoggerFactory.getLogger(AssetAuditServiceImpl::class.java)
    }

    /**
     * Scheduled Job to Audit the Asset for cases such as missing data, geocode mismatch, entitlements mismatch
     * frequency could be once in midnight
    */
    //@Scheduled(cron = "0 */10 * * * *")
    override fun auditAllAsset() : List<String>? {
        logger.info("Audit Asset Scheduler started")
        val t = System.currentTimeMillis()
        val assetIds = assetRepository.listAllActiveAssetId()
        assetIds.forEach {
            auditSingleAsset(it)
        }
        logger.info("Audit Asset Scheduler completed for Asset Count: ${assetIds.size} in "+(System.currentTimeMillis() - t)+" ms")
        return assetIds
    }

    override fun auditSingleAsset(assetId: String): String {
        performMissingDataAudit(assetId)
        performEntitlementsMismatchAudit(assetId)
        performScannedLocationAudit(assetId)
        return assetId
    }

    private fun performEntitlementsMismatchAudit(assetId: String) {
        val asset: Asset = assetRepository.findById(assetId).get()
        if(asset.contracts.isNotEmpty()){
            val assetServices = asset.entitlements.map{it.serviceNbr}.toList()
            val contractIds = asset.contracts.map{it.id!!}.toList()
            val contractList: List<Contract>? = contractRepository.findByIdIn(contractIds)
            val mismatchedContract: MutableList<String> = mutableListOf()
            contractList?.forEach{ contract ->
                val contractNbr = contract.contractNbr
                val contractServices = contract.entitlements.map{it.serviceNbr}.toList()
                if(!(assetServices equalsIgnoreOrder contractServices)){
                    mismatchedContract.add(contractNbr)
                    logger.info("contractNbr: $contractNbr contractServices: $contractServices, assetServices: $assetServices mismatched")
                }
            }

            if(mismatchedContract.isNotEmpty()){
                assetRepository.setServiceMismatchAndContractAndActionRequired(assetId,mismatchedContract.joinToString(separator = ","),
                    serviceMismatched = true,
                    actionRequired = true
                )
            }
        }
    }

    private fun performScannedLocationAudit(assetId: String) {
        val asset: Asset = assetRepository.findById(assetId).get()

        if(asset.site != null && (asset.site.latitude.isNullOrBlank()
                    || asset.site.longitude.isNullOrBlank())) {
            logger.info("Asset Site [${asset.site.ncrSiteId}] Latitude or Longitude is empty")
            siteRepository.setSiteStatus(asset.site.id!!, SiteStatus.LocationMismatch)
            assetRepository.setLocationMismatchAndActionRequired(assetId, locationMismatched = true, actionRequired = true)
        } else if(asset.site != null && !asset.scanLatitude.isNullOrBlank()
            && !asset.scanLongitude.isNullOrBlank()
            && !asset.site.latitude.isNullOrBlank()
            && !asset.site.longitude.isNullOrBlank()) {
            val siteLatitude = asset.site.latitude
            val siteLongitude = asset.site.latitude
            val diffDistance = haversineDistance(asset.scanLatitude!!.toDouble(), asset.scanLongitude!!.toDouble(),
                siteLatitude!!.toDouble(), siteLongitude!!.toDouble())
            if(diffDistance > permissibleAddressRadius.toDouble()){ //If range > permissible limit in meter
                assetRepository.setLocationMismatchAndActionRequired(assetId, locationMismatched = true, actionRequired = true)
                logger.info("diffDistance: $diffDistance")
            }else{
                logger.info("Valid Location/SiteNbr ${asset.site.ncrSiteId} - diffDistance: $diffDistance")
                assetRepository.markScannedLocationValidness(assetId)
            }

            // Perform checking the validity of Site Address[status=UnVerified] using GoogleAddress Validation API. If
            if(asset.site.siteStatus == null || asset.site.siteStatus == SiteStatus.UnVerified){
                val validateAddressResponse = outboundApiService.validateCustomerSiteAddress(asset.site)
                if(validateAddressResponse?.result?.verdict != null && (validateAddressResponse.result.verdict.hasInferredComponents == true
                            || validateAddressResponse.result.verdict.hasReplacedComponents == true
                            || validateAddressResponse.result.verdict.hasUnconfirmedComponents == true)
                ){
                    var suggestedAddress: String? = null
                    var suggestedGeotag: String? = null
                    var placeId: String? = null

                    if(validateAddressResponse.result.address != null){
                        suggestedAddress = validateAddressResponse.result.address.formattedAddress
                    }

                    if(validateAddressResponse.result.geocode?.location != null){
                        suggestedGeotag = validateAddressResponse.result.geocode.location.latitude + ","+ validateAddressResponse.result.geocode.location.longitude
                        placeId = validateAddressResponse.result.geocode.placeId
                    }
                    siteRepository.setSiteStatusSuggestedAddressAndGeotagAndPlaceIdAndResponseId(asset.site.id!!, SiteStatus.LocationMismatch, suggestedAddress, suggestedGeotag, placeId, validateAddressResponse.responseId)
                }else{
                    siteRepository.setSiteStatusSuggestedAddressAndGeotagAndPlaceIdAndResponseId(asset.site.id!!, SiteStatus.Verified, null, null, asset.site.placeId, validateAddressResponse?.responseId)
                }
            }
        }
    }

    private fun performMissingDataAudit(assetId: String){
        val asset: Asset = assetRepository.findById(assetId).get()
        val missingAttribute: MutableList<String> = mutableListOf()
        for(attribute in MandatoryAssetAttribute.values().toList()){
            val propertyValue: Any? = readInstanceProperty(asset, attribute.entityProperty)

            if(propertyValue == null){
                missingAttribute.add(attribute.name)
            }else if(propertyValue is String){
                if(propertyValue.isBlank()) missingAttribute.add(attribute.name)
            }
        }

        if(missingAttribute.isNotEmpty()){
            assetRepository.setMissingAttributeAndActionRequired(assetId, missingAttribute.joinToString (separator = ","),true)
        }
    }

    /**
     * Haversine formula used to get distances between two points on a sphere from their longitudes and latitudes.
     * @return Distance in kilometer s
     */
    private fun haversineDistance(sourceLat: Double, sourceLong: Double, destLat: Double, destLong: Double): Double {
        val earthRadiusKm: Double = 6372.8
        val dLat = Math.toRadians(destLat - sourceLat);
        val dLon = Math.toRadians(destLong - destLong);
        val originLat = Math.toRadians(sourceLat);
        val destinationLat = Math.toRadians(destLat);

        val a = Math.pow(Math.sin(dLat / 2), 2.toDouble()) + Math.pow(Math.sin(dLon / 2), 2.toDouble()) * Math.cos(originLat) * Math.cos(destinationLat);
        val c = 2 * Math.asin(Math.sqrt(a));
        return earthRadiusKm * c;
    }

}