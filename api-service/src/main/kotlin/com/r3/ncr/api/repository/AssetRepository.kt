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
import java.util.*

@Repository
interface AssetRepository : JpaRepository<Asset, String?>, JpaSpecificationExecutor<Asset> {

    fun findByProductId(productId: String): Optional<Asset>

    fun findByProductIdAndSerialNbr(productId: String, serialNbr: String): Optional<Asset>

    fun findBySerialNbr(serialNbr: String): Optional<Asset>

    fun findBySerialNbrIn(serialNbrs: List<String>): List<Asset>

    @Query("from Asset u where u.isactive = true and u.isdeleted = false")
    fun listActiveAssetWithPagination(pageable: Pageable): Page<Asset>

    @Query("from Asset u where u.customer.id=:customerId and u.isactive = true and u.isdeleted = false")
    fun listActiveAssetByCustomerWithPagination(customerId: String, pageable: Pageable): Page<Asset>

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

    fun findByFileId(fileId: String): List<Asset>

}
