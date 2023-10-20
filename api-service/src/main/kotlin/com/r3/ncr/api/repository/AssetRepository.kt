package com.r3.ncr.api.repository

import com.r3.ncr.api.model.Asset
import com.r3.ncr.cordapp.states.asset.AssetStatus
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.JpaSpecificationExecutor
import org.springframework.data.jpa.repository.Modifying
import org.springframework.data.jpa.repository.Query
import org.springframework.stereotype.Repository
import org.springframework.transaction.annotation.Transactional
import java.time.LocalDate
import java.util.*


@Repository
interface AssetRepository : JpaRepository<Asset, String?>, JpaSpecificationExecutor<Asset> {

    fun findByItemInstance(itemInstance: String): Asset?

    fun findByProductIdAndSerialNbr(productId: String, serialNbr: String): Asset?

    @Query("from Asset u where u.isactive = true and u.isdeleted = false")
    fun listActiveAssetWithPagination(pageable: Pageable): Page<Asset>

    @Modifying
    @Transactional
    @Query("update Asset set isactive = false, isdeleted = true where id = :assetId")
    fun deleteAsset(assetId: String)

    @Modifying
    @Transactional
    @Query("update Asset set ledgerId = :ledgerId where id = :assetId")
    fun setLedgerId(assetId: String, ledgerId: String)

    @Modifying
    @Transactional
    @Query("update Asset set status = :status where id = :assetId")
    fun updateStatus(assetId: String, status: AssetStatus)

    @Query(
        value = "select u.id from Assets u " +
                "where u.scan_processed = false and u.update_frozen = false " +
                "and u.active_contract_id is not null " +
                "order by u.active_contract_id",
        nativeQuery = true
    )
    fun listWithActiveContractAndPendingScanProcess(): List<String>

    @Modifying
    @Transactional
    @Query("update Asset set scanLatitude = :scanLatitude, scanLongitude = :scanLongitude where id = :assetId")
    fun updateScannedLatitudeLongitude(assetId: String, scanLatitude: String, scanLongitude: String)

    @Modifying
    @Transactional
    @Query("update Asset set scanLatitude = :scanLatitude, scanLongitude = :scanLongitude, newLocationScan = :newLocationScan, actionRequired = :actionRequired where id = :assetId")
    fun setUnknownLocationScannedAndActionRequired(
        assetId: String, scanLatitude: String, scanLongitude: String, newLocationScan: Boolean, actionRequired: Boolean
    )

    @Modifying
    @Transactional
    @Query("update Asset set lastScannedTimeStamp = :lastScannedTimeStamp where id = :assetId")
    fun updateLastScannedTimeStamp(assetId: String, lastScannedTimeStamp: LocalDate)

    @Modifying
    @Transactional
    @Query("update Asset set scanProcessed = false where id in (:assetIds)")
    fun markScanProcessRequire(assetIds: List<String>)

    @Modifying
    @Transactional
    @Query("update Asset set updateFrozen = :frozenStatus where id = :assetId")
    fun updateFrozenStatus(assetId: String, frozenStatus: Boolean)

    @Query("select id, itemInstance from Asset where id in (:assetIds)")
    fun findIdAndItemInstanceByIds(assetIds: List<String>): List<Array<Any>>

    @Query("select id from Asset a where a.latestActiveContract.id = :contractId and a.itemInstance not in (:itemInstances) ")
    fun findIdByItemInstancesNotInAndContract(itemInstances: Set<String>, contractId: String): List<String>

    @Modifying
    @Transactional
    @Query("update Asset set latestActiveContract = null where id in (:assetIds)")
    fun deAssociateAssetContract(assetIds: List<String>)

    @Query(
        value = "select u.id from Assets u where u.active_contract_id is null",
        nativeQuery = true
    )
    fun listAllContractRequiredAsset(): List<String>
}
