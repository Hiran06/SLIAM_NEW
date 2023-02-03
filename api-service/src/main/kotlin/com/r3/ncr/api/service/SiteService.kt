package com.r3.ncr.api.service

import com.r3.ncr.api.model.Site
import com.r3.ncr.api.repository.SiteRepository
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.stereotype.Service
import java.time.LocalDateTime
import java.util.UUID

interface SiteService {

    fun createSite(site: Site): Site
    fun getSiteById(siteId: String): Site
    fun listActiveSite(): List<Site>
    fun deleteSite(siteId: String)
    fun updateSite(siteId: String, site: Site): Site
}


@Service
class SiteServiceImpl(val siteRepository: SiteRepository) : SiteService {

    override fun createSite(site: Site): Site {
        if (siteRepository.findByNcrSiteId(site.ncrSiteId).isPresent)
            throw DataIntegrityViolationException("Site already exists with ncrSiteId ${site.ncrSiteId}")

        val newId = UUID.randomUUID()
        return siteRepository.save(site.copy(id = newId.toString()))
    }

    override fun getSiteById(siteId: String): Site = siteRepository.findById(siteId).get()

    override fun listActiveSite(): List<Site> {
        return siteRepository.listActiveSite().toList()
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