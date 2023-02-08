package com.r3.ncr.api.repository

import com.r3.ncr.api.model.Asset
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Modifying
import org.springframework.data.jpa.repository.Query
import org.springframework.stereotype.Repository
import org.springframework.transaction.annotation.Transactional
import java.util.*

@Repository
interface AssetRepository : JpaRepository<Asset, String?>{

    fun findByItemInstance(itemInstance: String): Optional<Asset>

    fun findByContractId(contractId: String): List<Asset>

    fun findByProductId(productId: String): Optional<Asset>

    fun findByProductIdAndSerialNbr(productId: String, serialNbr: String): Optional<Asset>

    fun findBySerialNbr(serialNbr: String): Optional<Asset>

    @Query("select u from Asset u where u.isactive = true and isdeleted = false")
    fun listActiveAsset(): List<Asset>

    @Modifying
    @Transactional
    @Query("update Asset set isdeleted = true where id = :assetId")
    fun deleteAsset(assetId: String)

}
