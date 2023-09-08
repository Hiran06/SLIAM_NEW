package com.r3.ncr.api.repository

import com.r3.ncr.api.model.Asset
import com.r3.ncr.api.model.Contract
import com.r3.ncr.cordapp.states.asset.AssetStatus
import org.hibernate.annotations.QueryHints.READ_ONLY
import org.hibernate.jpa.QueryHints.HINT_CACHEABLE
import org.hibernate.jpa.QueryHints.HINT_FETCH_SIZE
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.JpaSpecificationExecutor
import org.springframework.data.jpa.repository.Modifying
import org.springframework.data.jpa.repository.Query
import org.springframework.data.jpa.repository.QueryHints
import org.springframework.stereotype.Repository
import org.springframework.transaction.annotation.Transactional
import java.time.LocalDate
import java.util.*
import java.util.stream.Stream
import javax.persistence.QueryHint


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

    @Modifying
    @Transactional
    @Query("update Asset set missingAttributes = :missingAttributes, actionRequired = :actionRequired where id = :assetId")
    fun setMissingAttributeAndActionRequired(assetId: String, missingAttributes: String, actionRequired: Boolean)

    @Modifying
    @Transactional
    @Query("update Asset set serviceMismatched = :serviceMismatched, mismatchedContractNbrs= :mismatchedContractNbrs, actionRequired = :actionRequired where id = :assetId")
    fun setServiceMismatchAndContractAndActionRequired(
        assetId: String, mismatchedContractNbrs: String, serviceMismatched: Boolean, actionRequired: Boolean
    )

    @Query("select u.id from Asset u where (u.scanProcessed = false and u.updateFrozen = false and u.isdeleted = false) or u.requireContract = true")
    fun listAllScanProcessingPending(): List<String>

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
    @Query("update Asset set requireContract = :requireContract where id = :assetId")
    fun updateContractRequirement(assetId: String, requireContract: Boolean)

    @Modifying
    @Transactional
    @Query("update Asset set scanProcessed = false where id in (:assetIds)")
    fun markScanProcessRequire(assetIds: List<String>)

    @Modifying
    @Transactional
    @Query("update Asset set scanProcessed = true where id in (:assetIds)")
    fun markScanProcessed(assetIds: List<String>)

    @Query("select a.id from Asset a where a.assetClass = :assetClass")
    fun findAssetIdByAssetClass(assetClass: String): List<String>?

    @Modifying
    @Transactional
    @Query("update Asset set updateFrozen = :frozenStatus where id = :assetId")
    fun updateFrozenStatus(assetId: String, frozenStatus: Boolean)

    @Modifying
    @Transactional
    @Query("update Asset set actionRequired = :actionRequired where id = :assetId")
    fun updateActionRequired(assetId: String, actionRequired: Boolean)

    @Query("select id, itemInstance from Asset where id in (:assetIds)")
    fun findIdAndItemInstanceByIds(assetIds: List<String>): List<Array<Any>>

    @Query("select id from Asset a where a.latestActiveContract.id = :contractId and a.itemInstance not in (:itemInstances) ")
    fun findIdByItemInstancesNotInAndContract(itemInstances: Set<String>, contractId: String): List<String>

    @Modifying
    @Transactional
    @Query("update Asset set latestActiveContract = null where id in (:assetIds)")
    fun deAssociateAssetContract(assetIds: List<String>)

    @Query("select u.id from Asset u where u.requireContract = true and u.latestActiveContract is null")
    fun listAllContractRequiredAsset(): List<String>
}
