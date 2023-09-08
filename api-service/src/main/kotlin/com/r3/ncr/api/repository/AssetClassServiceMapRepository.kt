package com.r3.ncr.api.repository

import com.r3.ncr.api.model.AssetClassServiceMap
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.JpaSpecificationExecutor
import org.springframework.data.jpa.repository.Query
import org.springframework.stereotype.Repository

@Repository
interface AssetClassServiceMapRepository : JpaRepository<AssetClassServiceMap, String?>, JpaSpecificationExecutor<AssetClassServiceMap> {

    fun findByCustomerNbrAndAssetClassAndServiceId(customerNbr: String, assetClass: String, serviceId: String): AssetClassServiceMap?

    fun findByCustomerNbrAndAssetClass(customerNbr: String, assetClass: String): List<AssetClassServiceMap>?

    fun countByCustomerNbrAndAssetClass(customerNbr: String, assetClass: String): Int

    fun findByCustomerNbr(customerNbr: String): List<AssetClassServiceMap>

}

