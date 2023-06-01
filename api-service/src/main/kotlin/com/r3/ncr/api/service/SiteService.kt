package com.r3.ncr.api.service

import com.r3.ncr.api.model.Site
import com.r3.ncr.api.model.enum.SiteStatus
import com.r3.ncr.api.repository.SiteRepository
import com.r3.ncr.api.service.criteria.CriteriaSpecBuilderUtil
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.scheduling.annotation.Scheduled
import org.springframework.stereotype.Service
import java.time.LocalDateTime

interface SiteService {

    fun createSite(site: Site): String
    fun getSiteById(siteId: String): Site
    fun listActiveSite(paramMap: Map<String, String>, pageable: Pageable): Page<Site>
    fun deleteSite(siteId: String)
    fun updateSite(siteId: String, modifiedSite: Site): Site
    fun findSitesByCustomerId(customerId: String): List<Site>
    fun isValidCustomerSite(siteId: String, customerId: String): Boolean
    fun verifySiteAddress(site: Site)
    fun verifyAllUnverifiedSite()
}


@Service
class SiteServiceImpl(private val siteRepository: SiteRepository,
                      private val outboundApiService: OutboundApiService) : SiteService {

    override fun createSite(site: Site): String {
        siteRepository.findByNcrSiteId(site.ncrSiteId!!)?:
            throw DataIntegrityViolationException("Site either deleted or exists with ncrSiteId ${site.ncrSiteId}")

        val savedEntity = siteRepository.saveAndFlush(site)
        verifySiteAddress(savedEntity)
        return savedEntity.id!!
    }

    override fun getSiteById(siteId: String): Site = siteRepository.findById(siteId).get()

    override fun listActiveSite(paramMap: Map<String, String>, pageable: Pageable): Page<Site> {
        return siteRepository.findAll(CriteriaSpecBuilderUtil.buildSiteSpecification(paramMap), pageable)
    }

    override fun findSitesByCustomerId(customerId: String): List<Site> {
        return siteRepository.findByCustomer(customerId).toList()
    }

    override fun isValidCustomerSite(siteId: String, customerId: String): Boolean {
        return siteRepository.findCountByCustomerIdAndSiteId(siteId, customerId) > 0
    }

    override fun updateSite(siteId: String, modifiedSite: Site): Site {
        val site = siteRepository.getOne(siteId);

        val updatedSite = siteRepository.save(
            site.copy(
                name = modifiedSite.name ?: site.name,
                originalCorp = modifiedSite.originalCorp ?: site.originalCorp,
                branchNo = modifiedSite.branchNo ?: site.branchNo,
                sitePulse = modifiedSite.sitePulse ?: site.sitePulse,
                siteDuns = modifiedSite.siteDuns ?: site.siteDuns,
                addressLine1 = modifiedSite.addressLine1 ?: site.addressLine1,
                addressLine2 = modifiedSite.addressLine2 ?: site.addressLine2,
                city = modifiedSite.city ?: site.city,
                state = modifiedSite.state ?: site.state,
                province = modifiedSite.province ?: site.province,
                postalCode = modifiedSite.postalCode ?: site.postalCode,
                country = modifiedSite.country,
                latitude = modifiedSite.latitude ?: site.latitude,
                longitude = modifiedSite.longitude ?: site.longitude,
                serviceLocationCode = modifiedSite.serviceLocationCode ?: site.serviceLocationCode,
                siteUsage = modifiedSite.siteUsage ?: site.siteUsage,
                channelOrgCode = modifiedSite.channelOrgCode ?: site.channelOrgCode,
                sitePrefLang = modifiedSite.sitePrefLang ?: site.sitePrefLang,
                updatedBy = modifiedSite.updatedBy,
                updatedAt = LocalDateTime.now()
            )
        )
        verifySiteAddress(updatedSite)
        return updatedSite
    }

    override fun deleteSite(siteId: String) {
        siteRepository.findById(siteId).orElseThrow {
            error("Site Id:$siteId  does not exist")
        }
        siteRepository.deleteSite(siteId)
    }

    @Scheduled(cron = "0 */10 * * * *")
    override fun verifyAllUnverifiedSite(){
        val unverifiedSiteList = siteRepository.findBySiteStatus(SiteStatus.UnVerified)
        unverifiedSiteList?.forEach {site ->
            verifySiteAddress(site)
        }
    }

    override fun verifySiteAddress(site: Site){
        try {
            if(site.latitude.isNullOrBlank() || site.longitude.isNullOrBlank()) {
                AssetAuditServiceImpl.logger.info("Site [${site.ncrSiteId}] Latitude or Longitude is empty")
                siteRepository.setSiteStatus(site.id!!, SiteStatus.NoGeoTag)
            }

            if( site.siteStatus != SiteStatus.Verified){
                val validateAddressResponse = outboundApiService.validateCustomerSiteAddress(site)
                if(validateAddressResponse?.result?.verdict != null
                    && (validateAddressResponse.result.verdict.hasInferredComponents == true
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
                    siteRepository.setSiteStatusSuggestedAddressAndGeotagAndPlaceIdAndResponseId(site.id!!, SiteStatus.LocationMismatch, suggestedAddress, suggestedGeotag, placeId, validateAddressResponse.responseId)
                }else{
                    siteRepository.setSiteStatusSuggestedAddressAndGeotagAndPlaceIdAndResponseId(site.id!!, SiteStatus.Verified, null, null, site.placeId, validateAddressResponse?.responseId)
                }
            }
        }catch (e: Exception){
            e.printStackTrace()
        }
    }

}