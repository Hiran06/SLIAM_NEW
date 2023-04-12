package com.r3.ncr.api.repository

import com.r3.ncr.api.model.Entitlement
import com.r3.ncr.cordapp.states.ServiceCategory
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Modifying
import org.springframework.data.jpa.repository.Query
import org.springframework.stereotype.Repository
import org.springframework.transaction.annotation.Transactional
import java.util.*

@Repository
interface EntitlementRepository : JpaRepository<Entitlement, String?> {

    fun findByServiceNbr(serviceNbr: String): Optional<Entitlement>

    @Query("from Entitlement u where u.contractId = :contractId and u.serviceCategory = :serviceCategory and u.isactive = true and isdeleted = false")
    fun findOneByContractAndServiceCategory(contractId: String, serviceCategory: ServiceCategory): Optional<Entitlement>

    @Query("from Entitlement u where u.assetId = :assetId and u.serviceCategory = :serviceCategory and u.isactive = true and isdeleted = false")
    fun findOneByAssetAndServiceCategory(assetId: String, serviceCategory: ServiceCategory): Optional<Entitlement>

    @Query("from Entitlement u where u.contractId = :contractId and u.isactive = true and isdeleted = false")
    fun findByContract(contractId: String): List<Entitlement>

    @Query("from Entitlement u where u.assetId = :assetId and u.isactive = true and isdeleted = false")
    fun findByAsset(assetId: String): List<Entitlement>

    @Query("from Entitlement u where u.isactive = true and isdeleted = false")
    fun listActiveAssetContractEntitlement(): List<Entitlement>

    @Modifying
    @Transactional
    @Query("update Entitlement set isactive = false, isdeleted = true where id = :serviceId")
    fun deleteAssetContractEntitlement(serviceId: String)

}
