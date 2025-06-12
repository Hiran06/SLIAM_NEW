package com.r3.ncr.api.repository

import com.r3.ncr.api.model.AssetClassServiceMap
import com.r3.ncr.api.model.AssetServicesRaw
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.JpaSpecificationExecutor
import org.springframework.data.jpa.repository.Modifying
import org.springframework.data.jpa.repository.Query
import org.springframework.stereotype.Repository
import org.springframework.transaction.annotation.Transactional

@Repository
interface AssetServicesRawRepository : JpaRepository<AssetServicesRaw, String?>, JpaSpecificationExecutor<AssetServicesRaw> {
    @Query("from AssetServicesRaw asr where serviceStatus = 'ACTIVE' and itemInstance = :itemInstance and serviceNbr= :serviceNbr")
    fun findByItemInstanceAndServiceNbr(itemInstance: String, serviceNbr: String): List<AssetServicesRaw>?

    @Query("from AssetServicesRaw asr where asr.contractCategory = 'WARRANTY' and serviceStatus = 'ACTIVE' and itemInstance = :itemInstance")
    fun findWarrantyContractForAsset(itemInstance: String): List<AssetServicesRaw>

    @Modifying
    @Transactional
    @Query("update AssetServicesRaw set isProcessed = :status")
    fun updateProcessedStatus(status: Boolean)

    fun findByContractNbrAndContractModifierAndSublineNbr(contractNbr: String, contractModifier: String, sublineNbr: String): AssetServicesRaw?

}
