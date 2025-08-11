package com.r3.ncr.api.repository

import com.r3.ncr.api.model.SiteNameUpdates
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.JpaSpecificationExecutor
import org.springframework.data.jpa.repository.Query
import org.springframework.stereotype.Repository
import jakarta.persistence.Tuple
import java.time.Instant

@Repository
interface SiteNameUpdatesRepository : JpaRepository<SiteNameUpdates, String?>, JpaSpecificationExecutor<SiteNameUpdates> {

    fun findBySiteIdAndStatus(siteId: String?, status: SiteNameUpdates.SiteNameUpdateStatus): SiteNameUpdates?

    @Query(value = """SELECT c.customer_nbr, c.operating_unit, s.ncr_site_id, snu.new_site_name from sites s, site_name_updates snu, customers c where c.id = s.customer_id and s.id = snu.site_id 
        and snu.status = :status""", nativeQuery = true)
    fun findRecordsInPendingSync(status: String): List<Tuple>

    @Query(value = """SELECT a.id FROM site_name_updates snu, assets a where snu.asset_id = a.id and snu.new_site_name like %:newSiteName% and snu.status = :status""", nativeQuery = true)
    fun findAssetIdsForPartialMatchingSiteNameUpdates(newSiteName: String?, status: String) : List<String>

    @Query(value = """SELECT snu.* FROM site_name_updates snu, assets a where snu.asset_id = a.id and snu.status = :status and a.id IN :assetIds""", nativeQuery = true)
    fun findSiteNameUpdatesForAssets(assetIds: List<String>, status: String): List<SiteNameUpdates>

    @Query(value = """SELECT a.id FROM site_name_updates snu, assets a where snu.asset_id = a.id and snu.new_site_name = :newSiteName and snu.status = :status""", nativeQuery = true)
    fun findAssetIdsForExactMatchingSiteNameUpdates(newSiteName: String?, status: String): List<String>

    @Query(value = """SELECT status, COUNT(*) FROM site_name_updates GROUP BY status""", nativeQuery = true)
    fun findCountForAllStatusForSiteNameUpdates(): List<Array<Any>>

    @Query(value = """SELECT COUNT(*) FROM site_name_updates where update_request_time_stamp >= :cutOff or update_complete_time_stamp >= :cutOff""", nativeQuery = true)
    fun findRecentlyUpdatedCoount(cutOff: Instant): Long
}