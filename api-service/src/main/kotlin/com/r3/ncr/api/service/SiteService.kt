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
}


@Service
class SiteServiceImpl(private val siteRepository: SiteRepository) : SiteService {

    override fun createSite(site: Site): String {
        if (siteRepository.findByNcrSiteId(site.ncrSiteId).isPresent)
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
        return siteRepository.findByCustomerId(customerId).toList()
    }

    override fun updateSite(siteId: String, modifiedSite: Site): Site {
        val site = siteRepository.getOne(siteId);
        site.copy(name = modifiedSite.name,
            ncrSiteId = modifiedSite.ncrSiteId,
            updatedBy = modifiedSite.updatedBy,
            updatedAt = LocalDateTime.now(),
            orginalCorp = modifiedSite.orginalCorp
        )
        return siteRepository.save(site)
    }

    override fun deleteSite(siteId: String) {
        siteRepository.deleteSite(siteId)
    }

}