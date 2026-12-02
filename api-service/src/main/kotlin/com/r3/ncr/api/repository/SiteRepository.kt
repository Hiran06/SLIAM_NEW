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

    @Query(
        value = """
            WITH segments AS (
                SELECT site_search_norm(seg) AS seg
                FROM regexp_split_to_table(CAST(:q AS text), ',') AS seg
            ),
            search_terms AS (
                SELECT seg,
                    CASE WHEN seg LIKE '% %'
                        THEN ' ' || regexp_replace(seg, ' [^ ]+$', ' ') || '[^ ]*' || regexp_replace(seg, '^.* ', '')
                        ELSE ' [^ ]*' || seg
                    END AS pattern
                FROM segments WHERE seg <> ''
            ),
            search_term AS (
                SELECT site_search_norm(CAST(:q AS text)) AS term
            ),
            matches AS (
                SELECT s.*, t.term AS search_norm, split_part(t.term, ' ', 1) AS first_word
                FROM sites s
                CROSS JOIN search_term t
                WHERE t.term <> ''
                  AND s.is_active = true AND s.is_deleted = false
                  AND s.account_site_status_cd IS DISTINCT FROM 'I'
                  AND s.customer_id IN (SELECT c.id FROM customers c WHERE c.customer_nbr = :customerNbr)
                  AND (CAST(:excludeSiteId AS text) IS NULL OR s.id <> CAST(:excludeSiteId AS text))
                  AND EXISTS (SELECT 1 FROM search_terms)
                  AND NOT EXISTS (
                      SELECT 1 FROM search_terms k
                      WHERE NOT (
                          site_search_norm(s.ncr_site_id) LIKE '%' || k.seg || '%'
                          OR (' ' || coalesce(site_search_norm(s.address_line1), '') || ' ') ~ k.pattern
                          OR (' ' || coalesce(site_search_norm(s.address_line2), '') || ' ') ~ k.pattern
                          OR (' ' || coalesce(site_search_norm(s.city), '') || ' ') ~ k.pattern
                          OR (' ' || coalesce(site_search_norm(s.state), '') || ' ') ~ k.pattern
                          OR (' ' || coalesce(site_search_norm(s.postal_code), '') || ' ') ~ k.pattern
                      )
                  )
            )
            SELECT m.* FROM matches m
            ORDER BY CASE
                WHEN site_search_norm(m.ncr_site_id) = m.search_norm THEN 1
                WHEN site_search_norm(m.ncr_site_id) LIKE m.first_word || '%' THEN 2
                WHEN site_search_norm(m.address_line1) LIKE m.first_word || '%' THEN 3
                WHEN site_search_norm(m.address_line2) LIKE m.first_word || '%'
                  OR site_search_norm(m.city) LIKE m.first_word || '%'
                  OR site_search_norm(m.state) LIKE m.first_word || '%'
                  OR site_search_norm(m.postal_code) LIKE m.first_word || '%' THEN 4
                ELSE 5
            END, m.ncr_site_id
            LIMIT :limit
        """,
        nativeQuery = true
    )
    fun searchExactSites(
        @Param("q") q: String,
        @Param("customerNbr") customerNbr: String,
        @Param("excludeSiteId") excludeSiteId: String?,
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
