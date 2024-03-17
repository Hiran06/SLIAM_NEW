package com.r3.ncr.api.repository

import com.r3.ncr.api.model.AssetServicesRaw
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.JpaSpecificationExecutor
import org.springframework.stereotype.Repository

@Repository
interface AssetServicesRawRepository : JpaRepository<AssetServicesRaw, String?>, JpaSpecificationExecutor<AssetServicesRaw> {
    fun findByItemInstanceAndServiceNbr(itemInstance: String, serviceNbr: String): AssetServicesRaw?
}
