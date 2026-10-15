package com.r3.ncr.api.service

import com.r3.ncr.api.extensions.formatMessage
import com.r3.ncr.api.model.Site
import com.r3.ncr.api.model.enum.SiteStatus
import com.r3.ncr.api.repository.SiteRepository
import com.r3.ncr.api.service.criteria.CriteriaSpecBuilderUtil
import org.slf4j.Logger
import org.slf4j.LoggerFactory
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
    fun searchSites(q: String, mcns: List<String>?): List<Site>
}


@Service
class SiteServiceImpl(private val siteRepository: SiteRepository,
                      private val outboundApiService: OutboundApiService) : SiteService {

    companion object {
        private const val SEARCH_RESULT_LIMIT = 20
    }

    val logger: Logger = LoggerFactory.getLogger(this::class.java)

    override fun createSite(site: Site): String {
        if(siteRepository.findByNcrSiteId(site.ncrSiteId!!) != null){
            throw DataIntegrityViolationException("Site either deleted or exists with ncrSiteId ${site.ncrSiteId}")
        }
        val savedEntity = siteRepository.saveAndFlush(site)
        verifySiteAddress(savedEntity)
        return savedEntity.id!!
    }

    override fun getSiteById(siteId: String): Site = siteRepository.findById(siteId).get()

    override fun searchSites(q: String, mcns: List<String>?): List<Site> {
        if (mcns?.isEmpty() == true) return emptyList()
        return siteRepository.searchActiveSites(q, mcns != null, mcns ?: listOf(""), SEARCH_RESULT_LIMIT)
    }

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
        val site = siteRepository.getReferenceById(siteId);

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

    override fun verifyAllUnverifiedSite(){
        val unverifiedSiteList = siteRepository.findBySiteStatus(SiteStatus.UnVerified)
        unverifiedSiteList?.forEach {site ->
            verifySiteAddress(site)
        }
    }

    override fun verifySiteAddress(site: Site){
        try {
            if(site.latitude.isNullOrBlank() || site.longitude.isNullOrBlank()) {
                logger.info("Site [${site.ncrSiteId}] Latitude or Longitude is empty")
                siteRepository.setSiteStatus(site.id!!, SiteStatus.NoGeoTag)
            }

            if( site.siteStatus != SiteStatus.Verified){
                val validateAddressResponse = outboundApiService.validateCustomerSiteAddress(site)
                if(validateAddressResponse?.result?.verdict != null
                    && (validateAddressResponse.result.verdict.hasInferredComponents == true
                            || validateAddressResponse.result.verdict.hasReplacedComponents == true
                            || validateAddressResponse.result.verdict.hasUnconfirmedComponents == true)
                ){
                    val suggestedAddress = validateAddressResponse.result.address?.let{
                        validateAddressResponse.result.address.formattedAddress
                    }
                    siteRepository.setSiteStatusSuggestedAddressAndGeotag(site.id!!, SiteStatus.LocationMismatch, suggestedAddress, null)
                }else{
                    siteRepository.setSiteStatusSuggestedAddressAndGeotag(site.id!!, SiteStatus.Verified, null, null)
                }
            }
        }catch (e: Exception){
            logger.info("Site Validation Service failed. "+e.formatMessage())
        }
    }

}