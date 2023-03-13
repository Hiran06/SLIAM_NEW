package com.r3.ncr.api.repository

import com.r3.ncr.api.model.Asset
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

    @Query("from Asset u where u.contract.id=:contractId and u.isactive = true and isdeleted = false")
    fun findByContractId(contractId: String): List<Asset>

    fun findByProductId(productId: String): Optional<Asset>

    fun findByProductIdAndSerialNbr(productId: String, serialNbr: String): Optional<Asset>

    fun findBySerialNbr(serialNbr: String): Optional<Asset>

    @Query("from Asset u where u.isactive = true and u.isdeleted = false")
    fun listActiveAssetWithPagination(pageable: Pageable): Page<Asset>

    @Query("from Asset u where u.customer.id=:customerId and u.isactive = true and u.isdeleted = false")
    fun listActiveAssetByCustomerWithPagination(customerId: String, pageable: Pageable): Page<Asset>

    @Modifying
    @Transactional
    @Query("update Asset set contract = null, isactive = false, isdeleted = true where id = :assetId")
    fun deleteAsset(assetId: String)

}
