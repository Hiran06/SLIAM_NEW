package com.r3.ncr.api.service

import com.r3.ncr.api.model.Site
import com.r3.ncr.api.repository.SiteRepository
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.stereotype.Service
import java.time.LocalDateTime
import java.util.UUID

interface SiteService {

    fun createSite(site: Site): String
    fun getSiteById(siteId: String): Site
    fun listActiveSite(): List<Site>
    fun deleteSite(siteId: String)
    fun updateSite(siteId: String, modifiedSite: Site): Site
    fun findSitesByCustomerId(customerId: String): List<Site>
    fun isValidCustomerSite(siteId: String, customerId: String): Boolean
}


@Service
class SiteServiceImpl(private val siteRepository: SiteRepository) : SiteService {

    override fun createSite(site: Site): String {
        if (siteRepository.findByNcrSiteId(site.ncrSiteId!!).isPresent)
            throw DataIntegrityViolationException("Site already exists with ncrSiteId ${site.ncrSiteId}")

        val newId = UUID.randomUUID().toString()
        siteRepository.save(site.copy(id = newId))
        return newId
    }

    override fun getSiteById(siteId: String): Site = siteRepository.findById(siteId).get()

    override fun listActiveSite(): List<Site> {
        return siteRepository.listActiveSite().toList()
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
                ncrSiteId = modifiedSite.ncrSiteId,
                customer = modifiedSite.customer,
                name = modifiedSite.name,
                originalCorp = modifiedSite.originalCorp,
                branchNo = modifiedSite.branchNo,
                siteStatus = modifiedSite.siteStatus,
                sitePulse = modifiedSite.sitePulse,
                siteDuns = modifiedSite.siteDuns,
                addressLine1 = modifiedSite.addressLine1,
                addressLine2 = modifiedSite.addressLine2,
                city = modifiedSite.city,
                state = modifiedSite.state,
                province = modifiedSite.province,
                postalCode = modifiedSite.postalCode,
                country = modifiedSite.country,
                geotag = modifiedSite.geotag,
                serviceLocationCode = modifiedSite.serviceLocationCode,
                siteUsage = modifiedSite.siteUsage,
                channelOrgCode = modifiedSite.channelOrgCode,
                sitePrefLang = modifiedSite.sitePrefLang,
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