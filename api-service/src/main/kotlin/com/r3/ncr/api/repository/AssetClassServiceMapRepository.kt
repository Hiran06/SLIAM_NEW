package com.r3.ncr.api.repository

import com.r3.ncr.api.model.Asset
import com.r3.ncr.api.model.AssetClassServiceMap
import com.r3.ncr.api.model.Customer
import com.r3.ncr.api.repository.projections.CustomerResourcesStatsPj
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
interface AssetClassServiceMapRepository : JpaRepository<AssetClassServiceMap, String?> {

    fun findByCustomerNbrAndAssetClassAndServiceId(customerNbr: String, assetClass: String, serviceId: String): AssetClassServiceMap?

    fun findByCustomerNbrAndAssetClass(customerNbr: String, assetClass: String): List<AssetClassServiceMap>?

}

