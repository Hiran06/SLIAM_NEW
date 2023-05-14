package com.r3.ncr.api.service

import com.r3.ncr.api.model.Site
import com.r3.ncr.api.repository.SiteRepository
import com.r3.ncr.api.service.criteria.CriteriaSpecBuilderUtil
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.stereotype.Service
import java.time.LocalDateTime
import java.util.UUID

interface SiteService {

    fun createSite(site: Site): String
    fun getSiteById(siteId: String): Site
    fun listActiveSite(paramMap: Map<String, String>, pageable: Pageable): Page<Site>
    fun deleteSite(siteId: String)
    fun updateSite(siteId: String, modifiedSite: Site): Site
    fun findSitesByCustomerId(customerId: String): List<Site>
    fun isValidCustomerSite(siteId: String, customerId: String): Boolean
}


@Service
class SiteServiceImpl(private val siteRepository: SiteRepository) : SiteService {

    override fun createSite(site: Site): String {
        if (siteRepository.findByNcrSiteId(site.ncrSiteId!!).isPresent)
            throw DataIntegrityViolationException("Site either deleted or exists with ncrSiteId ${site.ncrSiteId}")

        val savedEntity = siteRepository.saveAndFlush(site)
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

        return siteRepository.save(
            site.copy(
                name = modifiedSite.name ?: site.name,
                originalCorp = modifiedSite.originalCorp ?: site.originalCorp,
                branchNo = modifiedSite.branchNo ?: site.branchNo,
                siteStatus = modifiedSite.siteStatus ?: site.siteStatus,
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
    }

    override fun deleteSite(siteId: String) {
        siteRepository.findById(siteId).orElseThrow {
            error("Site Id:$siteId  does not exist")
        }
        siteRepository.deleteSite(siteId)
    }

}