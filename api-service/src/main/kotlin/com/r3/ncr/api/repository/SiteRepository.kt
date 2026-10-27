package com.r3.ncr.api.repository


import com.r3.ncr.api.model.Site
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

    @Query(value = "SELECT set_config('pg_trgm.word_similarity_threshold', CAST(:threshold AS text), true)", nativeQuery = true)
    fun setWordSimilarityThreshold(@Param("threshold") threshold: Double): String

    // pg_trgm lives in schema public, which search_path may not include; keep the qualifiers.
    @Query(
        value = """
            WITH search_term AS (
                SELECT site_search_norm(CAST(:q AS text)) AS term
            ),
            candidates AS MATERIALIZED (
                SELECT s.*, t.term AS search_norm
                FROM sites s
                CROSS JOIN search_term t
                WHERE s.is_active = true AND s.is_deleted = false
                  AND s.account_site_status_cd IS DISTINCT FROM 'I'
                  AND s.customer_id IN (SELECT c.id FROM customers c WHERE c.customer_nbr = :customerNbr)
                  AND (CAST(:excludeSiteId AS text) IS NULL OR s.id <> CAST(:excludeSiteId AS text))
                  AND (
                      t.term OPERATOR(public.<%) site_search_norm(s.ncr_site_id)
                      OR t.term OPERATOR(public.<%) site_search_norm(s.address_line1)
                      OR t.term OPERATOR(public.<%) site_search_norm(s.address_line2)
                      OR t.term OPERATOR(public.<%) site_search_norm(s.city)
                      OR t.term OPERATOR(public.<%) site_search_norm(s.state)
                      OR t.term OPERATOR(public.<%) site_search_norm(s.postal_code)
                  )
            ),
            scored AS MATERIALIZED (
                SELECT c.*, GREATEST(
                    COALESCE(public.word_similarity(c.search_norm, site_search_norm(c.ncr_site_id)), 0),
                    COALESCE(public.word_similarity(c.search_norm, site_search_norm(c.address_line1)), 0),
                    COALESCE(public.word_similarity(c.search_norm, site_search_norm(c.address_line2)), 0),
                    COALESCE(public.word_similarity(c.search_norm, site_search_norm(c.city)), 0),
                    COALESCE(public.word_similarity(c.search_norm, site_search_norm(c.state)), 0),
                    COALESCE(public.word_similarity(c.search_norm, site_search_norm(c.postal_code)), 0)
                ) AS match_score
                FROM candidates c
            )
            SELECT m.* FROM scored m
            WHERE m.match_score >= :threshold
            ORDER BY m.match_score DESC
            LIMIT :limit
        """,
        nativeQuery = true
    )
    fun searchActiveSites(
        @Param("q") q: String,
        @Param("customerNbr") customerNbr: String,
        @Param("excludeSiteId") excludeSiteId: String?,
        @Param("threshold") threshold: Double,
        @Param("limit") limit: Int
    ): List<Site>

    @Query("from Site u where u.isactive = true and u.isdeleted = false")
    fun listActiveSiteWithPagination(pageable: Pageable): Page<Site>

    @Modifying
    @Transactional
    @Query("update Site set isactive = false, isdeleted = true where id = :siteId")
    @CacheEvict(value = ["sites"], cacheManager = "siteCacheManager", allEntries = true)
    fun deleteSite(siteId: String)

    @Modifying
    @Transactional
    @Query("update Site set siteStatus = :siteStatus ,suggestedAddress = :suggestedAddress, suggestedGeotag = :suggestedGeotag where id = :siteId")
    @CacheEvict(value = ["sites"], cacheManager = "siteCacheManager", allEntries = true)
    fun setSiteStatusSuggestedAddressAndGeotag(siteId: String, siteStatus: SiteStatus, suggestedAddress: String?, suggestedGeotag: String?)

    @Modifying
    @Transactional
    @Query("update Site set siteStatus = :siteStatus where id = :siteId")
    @CacheEvict(value = ["sites"], cacheManager = "siteCacheManager", allEntries = true)
    fun setSiteStatus(siteId: String, siteStatus: SiteStatus)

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

    @Modifying
    @Transactional
    @CacheEvict(value = ["sites"], cacheManager = "siteCacheManager", allEntries = true)
    override fun <S : Site?> saveAll(entities: Iterable<S>?): MutableList<S?>?

}
