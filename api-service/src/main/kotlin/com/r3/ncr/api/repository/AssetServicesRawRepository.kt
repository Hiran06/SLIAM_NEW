package com.r3.ncr.api.repository

import com.r3.ncr.api.model.AssetServicesRaw
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.JpaSpecificationExecutor
import org.springframework.data.jpa.repository.Modifying
import org.springframework.data.jpa.repository.Query
import org.springframework.stereotype.Repository
import org.springframework.transaction.annotation.Transactional
import jakarta.persistence.Tuple

@Repository
interface AssetServicesRawRepository : JpaRepository<AssetServicesRaw, String?>, JpaSpecificationExecutor<AssetServicesRaw> {
    @Query("from AssetServicesRaw asr where serviceStatus = 'ACTIVE' and itemInstance = :itemInstance and serviceNbr= :serviceNbr")
    fun findByItemInstanceAndServiceNbr(itemInstance: String, serviceNbr: String): List<AssetServicesRaw>?

    @Query("from AssetServicesRaw asr where serviceStatus = 'ACTIVE' ")
    fun findAllActive(): List<AssetServicesRaw>?

    @Query("from AssetServicesRaw asr where serviceStatus = 'ACTIVE' and itemInstance IN (:itemInstances)")
    fun findByItemInstances(itemInstances: Set<String>): List<AssetServicesRaw>

    @Query("from AssetServicesRaw asr where serviceStatus = 'ACTIVE' and itemInstance = :itemInstance")
    fun findByItemInstance(itemInstance: String): List<AssetServicesRaw>

    @Query("from AssetServicesRaw asr where asr.contractCategory = 'WARRANTY' and serviceStatus = 'ACTIVE' and itemInstance IN (:itemInstances)")
    fun findWarrantyContractForAsset(itemInstances: Set<String>): List<AssetServicesRaw>

    @Query("from AssetServicesRaw asr where asr.contractCategory = 'WARRANTY' and serviceStatus = 'ACTIVE'")
    fun findWarrantyContractForAllAsset(): List<AssetServicesRaw>

    @Modifying
    @Transactional
    @Query("update AssetServicesRaw set isProcessed = :status")
    fun updateProcessedStatus(status: Boolean)

    fun findByContractNbrAndContractModifierAndSublineNbr(contractNbr: String, contractModifier: String, sublineNbr: String): AssetServicesRaw?

    @Query("SELECT item_instance FROM asset_services_raw where subline_status = 'ACTIVE' GROUP BY item_instance, service_nbr HAVING COUNT(*) > 1;", nativeQuery = true)
    fun findAssetItemInstancesWithDuplicateServices(): List<String>

    @Query("SELECT asr.item_instance, asr.serial_nbr, asr.product_id, asr.customer_nbr, s.ncr_site_id, asr.service_nbr, asr.contract_nbr, asr.contract_modifier, asr.subline_nbr, dup.cnt AS count" +
            " FROM asset_services_raw asr" +
            " JOIN assets a ON asr.item_instance = a.item_instance" +
            " JOIN sites s ON a.site_id = s.id" +
            " JOIN (SELECT item_instance, service_nbr, COUNT(*) AS cnt FROM asset_services_raw WHERE subline_status = 'ACTIVE' GROUP BY item_instance, service_nbr HAVING COUNT(*) > 1) dup" +
            " ON asr.item_instance = dup.item_instance AND asr.service_nbr = dup.service_nbr" +
            " WHERE asr.subline_status = 'ACTIVE';", nativeQuery = true)
    fun findSkippedAssets(): List<Tuple>

    @Query("from AssetServicesRaw asr where asr.contractNbr = :contractNbr and asr.contractModifier = :contractModifier")
    fun findByContractNbrAndContractModifier(contractNbr: String, contractModifier: String): List<AssetServicesRaw>
}
