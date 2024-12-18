package com.r3.ncr.api.repository

import com.r3.ncr.api.model.AssetClassServiceMap
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.JpaSpecificationExecutor
import org.springframework.data.jpa.repository.Modifying
import org.springframework.data.jpa.repository.Query
import org.springframework.stereotype.Repository
import org.springframework.transaction.annotation.Transactional

@Repository
interface AssetClassServiceMapRepository : JpaRepository<AssetClassServiceMap, String?>, JpaSpecificationExecutor<AssetClassServiceMap> {

    fun findByCustomerNbrAndAssetClassAndServiceId(customerNbr: String, assetClass: String, serviceId: String): AssetClassServiceMap?

    fun findByCustomerNbrAndAssetClassAndServiceIdAndProductId(customerNbr: String, assetClass: String, serviceId: String, productId: String): AssetClassServiceMap?

    fun findByCustomerNbrAndAssetClass(customerNbr: String, assetClass: String): List<AssetClassServiceMap>?

    fun countByCustomerNbrAndAssetClass(customerNbr: String, assetClass: String): Int

    fun findByCustomerNbr(customerNbr: String): List<AssetClassServiceMap>

    @Modifying
    @Transactional
    @Query("update AssetClassServiceMap set isProcessed = :status")
    fun updateProcessedStatus(status: Boolean)

    fun findByIsProcessed(isProcessed: Boolean): List<AssetClassServiceMap>

    @Modifying
    @Transactional
    @Query("delete from AssetClassServiceMap where isProcessed = false")
    fun deleteUnprocessed()

    @Query("select distinct coverage from AssetClassServiceMap ")
    fun findUniqueCoverageCodes(): List<String>

}

