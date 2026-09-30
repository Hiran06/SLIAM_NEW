package com.r3.ncr.api.repository


import com.r3.ncr.api.model.Site
import com.r3.ncr.api.model.enum.AccountSiteStatus
import com.r3.ncr.api.model.enum.SiteStatus
import org.springframework.cache.annotation.CacheEvict
import org.springframework.cache.annotation.Cacheable
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.JpaSpecificationExecutor
import org.springframework.data.jpa.repository.Modifying
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import org.springframework.stereotype.Repository
import org.springframework.transaction.annotation.Transactional
import java.util.*

@Repository
interface SiteRepository : JpaRepository<Site, String?>, JpaSpecificationExecutor<Site> {

    @Cacheable(value = ["sites"], cacheManager = "siteCacheManager", key = "#ncrSiteId")
    fun findByNcrSiteId(ncrSiteId: String): Site?

    @Query("from Site u where u.ncrSiteId in (:ncrSiteIds)")
    fun findAllByNcrSiteIds(ncrSiteIds: List<String>): List<Site>

    @Query("from Site u where u.customer.customerNbr=:customerNbr and u.ncrSiteId = :ncrSiteId")
    fun findByNcrSiteIdAndCustomerNbr(ncrSiteId: String, customerNbr: String): Site?

    @Query("select count(u.id) from Site u where u.customer.id=:customerId and u.id = :siteId and u.isactive = true and isdeleted = false")
    fun findCountByCustomerIdAndSiteId(siteId:String, customerId: String): Int

    @Query("from Site u where u.customer.id=:customerId and u.isactive = true and isdeleted = false")
    fun findByCustomer(customerId: String): List<Site>

    @Query("from Site u where u.isactive = true and u.isdeleted = false")
    fun listActiveSiteWithPagination(pageable: Pageable): Page<Site>

    @Modifying
    @Transactional
    @Query("update Site set isactive = false, isdeleted = true where id = :siteId and ncrSiteId = :ncrSiteId")
    @CacheEvict(value = ["sites"], cacheManager = "siteCacheManager", key = "#ncrSiteId")
    fun deleteSite(@Param("siteId") siteId: String, @Param("ncrSiteId") ncrSiteId: String)

    @Modifying
    @Transactional
    @Query("update Site set siteStatus = :siteStatus ,suggestedAddress = :suggestedAddress, suggestedGeotag = :suggestedGeotag where id = :siteId and ncrSiteId = :ncrSiteId")
    @CacheEvict(value = ["sites"], cacheManager = "siteCacheManager", key = "#ncrSiteId")
    fun setSiteStatusSuggestedAddressAndGeotag(
        @Param("siteId") siteId: String,
        @Param("ncrSiteId") ncrSiteId: String,
        @Param("siteStatus") siteStatus: SiteStatus,
        @Param("suggestedAddress") suggestedAddress: String?,
        @Param("suggestedGeotag") suggestedGeotag: String?
    )

    @Modifying
    @Transactional
    @Query("update Site set siteStatus = :siteStatus where id = :siteId and ncrSiteId = :ncrSiteId")
    @CacheEvict(value = ["sites"], cacheManager = "siteCacheManager", key = "#ncrSiteId")
    fun setSiteStatus(@Param("siteId") siteId: String, @Param("ncrSiteId") ncrSiteId: String, @Param("siteStatus") siteStatus: SiteStatus)

    @Query("from Site u where u.customer.customerNbr=:customerNbr and u.isactive = true and isdeleted = false")
    fun findByCustomerNbr(customerNbr: String): List<Site>

    fun findBySiteStatus(siteStatus: SiteStatus): List<Site>?

    @Modifying
    @Transactional
    @CacheEvict(value = ["sites"], cacheManager = "siteCacheManager", key = "#p0.ncrSiteId")
    override fun <S : Site?> save(entity: S): S

    @Modifying
    @Transactional
    @CacheEvict(value = ["sites"], cacheManager = "siteCacheManager", key = "#p0.ncrSiteId")
    override fun <S : Site?> saveAndFlush(entity: S): S

}
