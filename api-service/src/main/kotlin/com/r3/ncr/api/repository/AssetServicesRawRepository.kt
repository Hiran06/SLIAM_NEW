package com.r3.ncr.api.repository

import com.r3.ncr.api.model.AssetServicesRaw
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.JpaSpecificationExecutor
import org.springframework.data.jpa.repository.Query
import org.springframework.stereotype.Repository

@Repository
interface AssetServicesRawRepository : JpaRepository<AssetServicesRaw, String?>, JpaSpecificationExecutor<AssetServicesRaw> {
    fun findByItemInstanceAndServiceNbr(itemInstance: String, serviceNbr: String): AssetServicesRaw?

    @Query("from AssetServicesRaw asr where asr.contractCategory = 'WARRANTY' and serviceStatus = 'ACTIVE' and itemInstance = :itemInstance")
    fun findWarrantyContractForAsset(itemInstance: String): List<AssetServicesRaw>

    fun findByItemInstance(itemInstance: String): List<AssetServicesRaw>
}
