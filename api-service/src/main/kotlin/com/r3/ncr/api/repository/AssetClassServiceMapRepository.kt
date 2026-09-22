package com.r3.ncr.api.repository

import com.r3.ncr.api.model.AssetClassServiceMap
import com.r3.ncr.api.model.ServiceType
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.JpaSpecificationExecutor
import org.springframework.data.jpa.repository.Modifying
import org.springframework.data.jpa.repository.Query
import org.springframework.stereotype.Repository
import org.springframework.transaction.annotation.Transactional

@Repository
interface AssetClassServiceMapRepository : JpaRepository<AssetClassServiceMap, String?>, JpaSpecificationExecutor<AssetClassServiceMap> {

    fun findByCustomerNbrAndAssetClassAndServiceId(customerNbr: String, assetClass: String, serviceId: ServiceType?): AssetClassServiceMap?

    fun findByCustomerNbrAndAssetClassAndServiceIdAndProductId(customerNbr: String, assetClass: String, serviceId: ServiceType?, productId: String): AssetClassServiceMap?

    //fun findByCustomerNbrAndAssetClassAndServiceIdAndProductIdAndIsdeletedFalse(customerNbr: String, assetClass: String, serviceId: ServiceType?, productId: String): AssetClassServiceMap?

    fun findByCustomerNbrAndAssetClass(customerNbr: String, assetClass: String): List<AssetClassServiceMap>?

    fun countByCustomerNbrAndAssetClassAndProductIdAndIsdeletedFalse(customerNbr: String, assetClass: String, productId: String): Int

    fun findByCustomerNbrAndAssetClassAndProductIdAndIsdeletedFalse(customerNbr: String, assetClass: String, productId: String): List<AssetClassServiceMap>

    fun countByCustomerNbrAndAssetClass(customerNbr: String, assetClass: String): Int
    @Query("SELECT * FROM asset_class_service_map WHERE customer_nbr = :customerNbr and is_active=true and is_deleted=false", nativeQuery = true)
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

    @Query("select distinct coverage from AssetClassServiceMap where isactive =true and isdeleted =false")
    fun findUniqueCoverageCodes(): List<String>

    @Query("select distinct st.service_nbr  from asset_class_service_map asm, service_types st where st.id = asm.SERVICE_ID and is_deleted = false", nativeQuery = true)
    fun findUniqueServices(): List<String>

    @Query("select distinct asm.product_id  from asset_class_service_map asm where is_deleted = false", nativeQuery = true)
    fun findUniquePID(): List<String>

    @Modifying
    @Transactional
    @Query("UPDATE AssetClassServiceMap SET isactive = false, isdeleted = true, updatedAt = CURRENT_TIMESTAMP, updatedBy = :updatedBy WHERE id IN :ids")
    fun softDeleteByIds(ids: List<String>, updatedBy: String = "ncr-admin")

    @Query("""FROM AssetClassServiceMap acsm 
        INNER JOIN ServiceType st ON acsm.serviceId = st 
        WHERE acsm.customerNbr = :customerNbr 
        AND acsm.assetClass = :assetClass 
        AND acsm.productId = :productId 
        AND st.serviceNbr = :serviceNbr 
        AND acsm.isdeleted = true""")
    fun findDeletedCustomerMapRecord(
        customerNbr: String,
        assetClass: String,
        productId: String,
        serviceNbr: String
    ): AssetClassServiceMap?

    @Query("""
        SELECT COUNT(acsm) > 0 FROM AssetClassServiceMap acsm 
        INNER JOIN ServiceType st ON acsm.serviceId = st 
        WHERE acsm.customerNbr = :customerNbr 
        AND acsm.assetClass = :assetClass 
        AND acsm.productId = :productId 
        AND st.serviceNbr = :serviceNbr 
        AND acsm.isdeleted = false
    """)
    fun existsByCustomerNbrAndAssetClassAndProductIdAndServiceNbr(
        customerNbr: String,
        assetClass: String,
        productId: String,
        serviceNbr: String
    ): Boolean

    @Query("""
        SELECT COUNT(acsm) > 0 FROM AssetClassServiceMap acsm 
        INNER JOIN ServiceType st ON acsm.serviceId = st 
        WHERE acsm.customerNbr = :customerNbr 
        AND acsm.assetClass = :assetClass 
        AND acsm.productId = :productId 
        AND st.serviceNbr = :serviceNbr 
        AND acsm.isdeleted = false
        AND acsm.id <> :id
    """)
    fun existsByCustomerNbrAndAssetClassAndProductIdAndServiceNbrId(
        customerNbr: String,
        assetClass: String,
        productId: String,
        serviceNbr: String,
        id: String
    ): Boolean

    @Query("""
        FROM AssetClassServiceMap acsm 
        INNER JOIN ServiceType st ON acsm.serviceId = st 
        WHERE acsm.customerNbr = :customerNbr 
        AND acsm.assetClass = :assetClass 
        AND acsm.productId = :productId 
        AND st.serviceNbr = :serviceNbr 
        AND acsm.isdeleted = false
    """)
    fun findByCustomerNbrAndAssetClassAndProductIdAndServiceNbr(
        customerNbr: String,
        assetClass: String,
        productId: String,
        serviceNbr: String
    ): AssetClassServiceMap?

    @Query("""
        FROM AssetClassServiceMap acsm 
        INNER JOIN ServiceType st ON acsm.serviceId = st 
        WHERE acsm.customerNbr = :customerNbr 
        AND acsm.assetClass = :assetClass 
        AND st.serviceNbr = :serviceNbr 
        AND acsm.isdeleted = false
    """)
    fun findByCustomerNbrAndAssetClassAndServiceNbr(
        customerNbr: String,
        assetClass: String,
        serviceNbr: String
    ): AssetClassServiceMap?
}

