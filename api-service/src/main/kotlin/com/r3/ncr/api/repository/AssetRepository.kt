package com.r3.ncr.api.repository

import com.r3.ncr.api.model.Asset
import com.r3.ncr.cordapp.states.asset.AssetStatus
import org.springframework.cache.annotation.CacheEvict
import org.springframework.cache.annotation.Cacheable
import org.springframework.cache.annotation.Caching
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.JpaSpecificationExecutor
import org.springframework.data.jpa.repository.Modifying
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import org.springframework.stereotype.Repository
import org.springframework.transaction.annotation.Transactional
import java.time.LocalDate
import java.util.*


@Repository
interface AssetRepository : JpaRepository<Asset, String?>, JpaSpecificationExecutor<Asset> {


    @Override
    @Cacheable(value = ["assets"], cacheManager = "assetCacheManager", key = "#id")
    fun findById(id: String): Optional<Asset>

    @Cacheable(value = ["assetsByItemInstance"], cacheManager = "assetCacheManager", key = "#itemInstance")
    fun findByItemInstance(itemInstance: String): Asset?

    @Query("from Asset u where u.itemInstance in (:itemInstances)")
    fun findByItemInstances(itemInstances: List<String>): List<Asset>

    @Query("from Asset u where u.itemInstance = :itemInstance")
    fun findByItemInstanceNoCache(itemInstance: String): Asset?

    // Used by StubContractService - NCR-1064
    @Query("select u from Assets u inner join Contract_Assets ca on u.item_instance = :itemInstance " +
            " and u.id = ca.asset_id and u.is_active = true" +
            " and u.is_deleted = false", nativeQuery = true)
    fun findAssetAndContractAssetsByItemInstance(itemInstance: String): Asset?

    fun findByProductIdAndSerialNbr(productId: String, serialNbr: String): Asset?

    @Query("from Asset u where u.serialNbr in (:serialNbrs)")
    fun findAllBySerialNbr(serialNbrs: List<String>): List<Asset>

    @Query("from Asset u where u.isactive = true and u.isdeleted = false")
    fun listActiveAssetWithPagination(pageable: Pageable): Page<Asset>

    @Modifying
    @Transactional
    @Query("update Asset set isactive = false, isdeleted = true where id = :assetId and itemInstance = :itemInstance")
    @Caching(evict = [
        CacheEvict(value = ["assets"], cacheManager = "assetCacheManager", key = "#assetId"),
        CacheEvict(value = ["assetsByItemInstance"], cacheManager = "assetCacheManager", key = "#itemInstance")
    ])
    fun deleteAsset(@Param("assetId") assetId: String, @Param("itemInstance") itemInstance: String)

    @Modifying
    @Transactional
    @Query("update Asset set ledgerId = :ledgerId where id = :assetId and itemInstance = :itemInstance")
    @Caching(evict = [
        CacheEvict(value = ["assets"], cacheManager = "assetCacheManager", key = "#assetId"),
        CacheEvict(value = ["assetsByItemInstance"], cacheManager = "assetCacheManager", key = "#itemInstance")
    ])
    fun setLedgerId(@Param("assetId") assetId: String, @Param("ledgerId") ledgerId: String, @Param("itemInstance") itemInstance: String)

    @Modifying
    @Transactional
    @Query("update Asset set status = :status where id = :assetId and itemInstance = :itemInstance")
    @Caching(evict = [
        CacheEvict(value = ["assets"], cacheManager = "assetCacheManager", key = "#assetId"),
        CacheEvict(value = ["assetsByItemInstance"], cacheManager = "assetCacheManager", key = "#itemInstance")
    ])
    fun updateStatus(@Param("assetId") assetId: String, @Param("status") status: AssetStatus, @Param("itemInstance") itemInstance: String)

    @Query(
        value = "select u.id from Assets u where u.scan_processed = false and u.update_frozen = false and u.ib_status != 'D' order by id",
        nativeQuery = true
    )
    fun listAssetsPendingScanProcess(): List<String>

    @Modifying
    @Transactional
    @Query("update Asset set scanLatitude = :scanLatitude, scanLongitude = :scanLongitude where id = :assetId and itemInstance = :itemInstance")
    @Caching(evict = [
        CacheEvict(value = ["assets"], cacheManager = "assetCacheManager", key = "#assetId"),
        CacheEvict(value = ["assetsByItemInstance"], cacheManager = "assetCacheManager", key = "#itemInstance")
    ])
    fun updateScannedLatitudeLongitude(
        @Param("assetId") assetId: String,
        @Param("itemInstance") itemInstance: String,
        @Param("scanLatitude") scanLatitude: String,
        @Param("scanLongitude") scanLongitude: String
    )

    @Modifying
    @Transactional
    @Query("update Asset set scanLatitude = :scanLatitude, scanLongitude = :scanLongitude where id = :assetId")
    @CacheEvict(value = ["assets","assetsByItemInstance"], cacheManager = "assetCacheManager", allEntries = true)
    fun updateScannedLatitudeLongitude(assetId: String, scanLatitude: String, scanLongitude: String)

    @Modifying
    @Transactional
    @Query("update Asset set scanLatitude = :scanLatitude, scanLongitude = :scanLongitude, newLocationScan = :newLocationScan where id = :assetId")
    @CacheEvict(value = ["assets","assetsByItemInstance"], cacheManager = "assetCacheManager", allEntries = true)
    fun setUnknownLocationScannedAndActionRequired(
        assetId: String, scanLatitude: String, scanLongitude: String, newLocationScan: Boolean
    )

    @Modifying
    @Transactional
    @Query("update Asset set lastScannedTimeStamp = :lastScannedTimeStamp where id = :assetId and itemInstance = :itemInstance")
    @Caching(evict = [
        CacheEvict(value = ["assets"], cacheManager = "assetCacheManager", key = "#assetId"),
        CacheEvict(value = ["assetsByItemInstance"], cacheManager = "assetCacheManager", key = "#itemInstance")
    ])
    fun updateLastScannedTimeStamp(
        @Param("assetId") assetId: String,
        @Param("itemInstance") itemInstance: String,
        @Param("lastScannedTimeStamp") lastScannedTimeStamp: LocalDate
    )

    @Modifying
    @Transactional
    @Query("update Asset set scanProcessed = false where id = :assetId and itemInstance = :itemInstance")
    @Caching(evict = [
        CacheEvict(value = ["assets"], cacheManager = "assetCacheManager", key = "#assetId"),
        CacheEvict(value = ["assetsByItemInstance"], cacheManager = "assetCacheManager", key = "#itemInstance")
    ])
    fun markScanProcessRequire(@Param("assetId") assetId: String, @Param("itemInstance") itemInstance: String)

    @Modifying
    @Transactional
    @Query("update Asset set scanProcessed = false where id in (:assetIds)")
    @CacheEvict(value = ["assets","assetsByItemInstance"], cacheManager = "assetCacheManager", allEntries = true)
    fun markScanProcessRequire(assetIds: List<String>)

    @Modifying
    @Transactional
    @Query("update Asset set scanProcessed = true where id in (:assetIds)")
    fun markScanProcessed(assetIds: List<String>)

    @Modifying
    @Transactional
    @Query("update Asset set scanProcessed = false where id = :assetId and itemInstance = :itemInstance")
    @Caching(evict = [
        CacheEvict(value = ["assets"], cacheManager = "assetCacheManager", key = "#assetId"),
        CacheEvict(value = ["assetsByItemInstance"], cacheManager = "assetCacheManager", key = "#itemInstance")
    ])
    fun markScanProcessRequireByItemInstance(@Param("assetId") assetId: String, @Param("itemInstance") itemInstance: String)

    @Modifying
    @Transactional
    @Query("update Asset set scanProcessed = false where itemInstance in (:itemInstances)")
    @CacheEvict(value = ["assets","assetsByItemInstance"], cacheManager = "assetCacheManager", allEntries = true)
    fun markScanProcessRequireByItemInstance(itemInstances: List<String>)

    @Modifying
    @Transactional
    @Query("update Asset set lastScannedTimeStamp = :lastScannedTimeStamp, scanProcessed = false where id = :assetId and itemInstance = :itemInstance")
    @Caching(evict = [
        CacheEvict(value = ["assets"], cacheManager = "assetCacheManager", key = "#assetId"),
        CacheEvict(value = ["assetsByItemInstance"], cacheManager = "assetCacheManager", key = "#itemInstance")
    ])
    fun updateScannedTimeStampAndScanProcessRequired(
        @Param("assetId") assetId: String,
        @Param("itemInstance") itemInstance: String,
        @Param("lastScannedTimeStamp") lastScannedTimeStamp: LocalDate
    )

    @Modifying
    @Transactional
    @Query("update Asset set lastScannedTimeStamp = :lastScannedTimeStamp, scanProcessed = false where id in (:assetIds)")
    @CacheEvict(value = ["assets","assetsByItemInstance"], cacheManager = "assetCacheManager", allEntries = true)
    fun updateScannedTimeStampAndScanProcessRequired(assetIds: List<String>, lastScannedTimeStamp: LocalDate)

    @Modifying
    @Transactional
    @Query("update Asset set updateFrozen = :frozenStatus where id = :assetId and itemInstance = :itemInstance")
    @Caching(evict = [
        CacheEvict(value = ["assets"], cacheManager = "assetCacheManager", key = "#assetId"),
        CacheEvict(value = ["assetsByItemInstance"], cacheManager = "assetCacheManager", key = "#itemInstance")
    ])
    fun updateFrozenStatus(
        @Param("assetId") assetId: String,
        @Param("frozenStatus") frozenStatus: Boolean,
        @Param("itemInstance") itemInstance: String
    )

    @Query("select id, itemInstance from Asset where id in (:assetIds)")
    fun findIdAndItemInstanceByIds(assetIds: List<String>): List<Array<Any>>

    @Query("select a.* from Assets a inner join Contract_Assets ca on a.id = ca.asset_id where ca.contract_Id = :contractId and a.item_Instance not in (:itemInstances)",
        nativeQuery = true)
    fun findIdByItemInstancesNotInAndContract(itemInstances: Set<String>, contractId: String): List<Asset>

    @Query(
        value = "select u.id from Assets u inner join Contract_Assets ca on u.id = ca.asset_id",
        nativeQuery = true
    )
    fun listAllAssetsWithContracts(): List<String>


    @Query(value= """SELECT DISTINCT a.ID FROM Assets a
        JOIN Customers c ON c.ID = a.CUSTOMER_ID
        WHERE a.ASSET_CLASS = :assetClass AND c.CUSTOMER_NBR = :customer""",
        nativeQuery = true)
    fun findAssetIdByCustomerAndAssetClass(customer: String, assetClass: String): List<String>

    @Query(value= """SELECT DISTINCT a.ID FROM Assets a
        JOIN Customers c ON c.ID = a.CUSTOMER_ID
        WHERE a.ASSET_CLASS = :assetClass AND a.PRODUCT_ID = :productId AND c.CUSTOMER_NBR = :customer""",
        nativeQuery = true)
    fun findAssetIdByCustomerAssetClassAndProductId(customer: String, assetClass: String, productId: String): List<String>

    @Modifying
    @Transactional
    @Query("update Asset set autoUpdated = false where id = :assetId and itemInstance = :itemInstance")
    @Caching(evict = [
        CacheEvict(value = ["assets"], cacheManager = "assetCacheManager", key = "#assetId"),
        CacheEvict(value = ["assetsByItemInstance"], cacheManager = "assetCacheManager", key = "#itemInstance")
    ])
    fun resetAutoUpdated(@Param("assetId") assetId: String, @Param("itemInstance") itemInstance: String)

    @Modifying
    @Transactional
    @Caching( evict = [
        CacheEvict(value = ["assets"], cacheManager = "assetCacheManager", key = "#p0.getId()"),
        CacheEvict(value =["assetsByItemInstance"], cacheManager = "assetCacheManager", key = "#p0.getItemInstance()")
    ])
    override fun <S : Asset?> save(entity: S): S

    @Modifying
    @Transactional
    @Caching( evict = [
        CacheEvict(value = ["assets"], cacheManager = "assetCacheManager", key = "#p0.getId()"),
        CacheEvict(value = ["assetsByItemInstance"], cacheManager = "assetCacheManager", key = "#p0.getItemInstance()")
    ])
    override fun <S : Asset?> saveAndFlush(entity: S): S

    @Query(value = """SELECT a.* from Assets a LEFT JOIN Customers c on c.ID = a.CUSTOMER_ID LEFT JOIN service_tag_updates stu on stu.asset_id = a.id
                where lower(a.SERVICE_TAG) = lower(:serviceTag) AND c.CUSTOMER_NBR = :customerNbr and (stu.asset_id is null or stu.status = 'Completed')""",
        nativeQuery = true)
    fun findExistingAssetsWithServiceTagWithNoUpdateForCustomer(serviceTag: String?, customerNbr: String?): List<Asset>

    @Query(value = """SELECT a.* from Assets a LEFT JOIN service_tag_updates stu on stu.asset_id = a.id
                where lower(a.SERVICE_TAG) = lower(:serviceTag) and (stu.asset_id is null or stu.status = 'Completed')""",
        nativeQuery = true)
    fun findExistingAssetsWithServiceTagWithNoUpdate(serviceTag: String?): List<Asset>

    @Query(value = """SELECT a.* from Assets a LEFT JOIN service_tag_updates stu on stu.asset_id = a.id
                where lower(a.SERVICE_TAG) like lower(CONCAT('%', :serviceTag, '%')) and (stu.asset_id is null or stu.status = 'Completed')""",
        nativeQuery = true)
    fun findExistingAssetsWithServiceTagLikeWithNoUpdate(serviceTag: String?): List<Asset>

    fun findByCustomerId(customerNbr: String): List<Asset>

    @Query(value = """SELECT a.ID from Assets a where exists (select 1 from Services s where a.ID = s.ASSET_ID)""",
        nativeQuery = true)
    fun findAssetsWithEntitlements() : List<String>

    @Query(value = """SELECT DISTINCT s.ASSET_ID FROM Services s WHERE s.ASSET_ID IN (:assetIds) AND s.IS_ACTIVE = true""",
        nativeQuery = true)
    fun findAssetIdsWithActiveServices(assetIds: Collection<String>): List<String>

    @Query(value = """SELECT a.ID from Assets a LEFT JOIN Services s  on a.ID=s.ASSET_ID where s.ASSET_ID is null""",
        nativeQuery = true)
    fun findAssetsWithNoEntitlements() : List<String>

    fun findBySiteId(siteId: String?): List<Asset>

    @Query(value = """select a.id from assets a left join sites s on a.site_id = s.id left join site_name_updates snu on snu.site_id = s.id where (lower(s.name) like lower(CONCAT('%', :siteName, '%')) and (snu.asset_id is null or snu.status = 'Completed')) or (lower(snu.new_site_name) like lower(CONCAT('%', :siteName, '%')) and snu.status = :status)""", nativeQuery = true)
    fun findAssetIdsForSiteName(siteName: String?, status: String): List<String>

    @Query(value = """select a.id from assets a left join service_tag_updates stu on stu.asset_id = a.id where a.service_tag = '' and (stu.asset_id is null or stu.status = 'Completed')""", nativeQuery = true)
    fun findAssetIdsForBlankServiceTagButNoUpdate(): List<String>

//    @Query(value = "select a.id, a.item_instance, a.ib_status, s.ncr_site_id  from ncr_schema.assets a left join ncr_schema.sites s on a.site_id = s.id where a.item_instance in (:itemInstances)", nativeQuery = true)
//    fun findAssetsForMCNProcessing(itemInstances: List<String>): List<AssetCache>

    @Query("from Asset where itemInstance in (:itemInstances)")
    fun findAssetsByItemInstances(itemInstances: List<String>): List<Asset>

//    @Query
//    fun findAssetByCustomerNumberWithNoEntitlement(customerNbrs: List<String>): List<Asset>

    @Modifying
    @Transactional
    @Query("update assets set auto_updated = false where id in (:assetIds)", nativeQuery = true)
    fun resetAutoUpdated(assetIds: List<String>)

    @Query("from Asset u where u.id in (:assetIds)")
    fun findAllAssetByIds(assetIds: List<String>): List<Asset>

    /**
     * Force-exits all assets still pending in the audit queue.
     * Called at the end of the automation rule job (finally block) to ensure
     * no assets remain stuck with scan_processed=false.
     */
    @Modifying
    @Transactional
    @Query(
        value = "update assets set scan_processed = true, remark = 'AutoRuleJob-Force Exit Audit Queue' where scan_processed = false",
        nativeQuery = true
    )
    fun forceExitAuditQueue()
}
