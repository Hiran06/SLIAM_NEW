package com.r3.ncr.api.repository

import com.r3.ncr.api.model.Service
import com.r3.ncr.api.model.enum.ServiceCategory
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Modifying
import org.springframework.data.jpa.repository.Query
import org.springframework.stereotype.Repository
import org.springframework.transaction.annotation.Transactional
import java.util.*

@Repository
interface ServiceRepository : JpaRepository<Service, String?> {

    fun findByServiceNbr(serviceNbr: String): Optional<Service>

    @Query("from Service u where u.contractId = :contractId and u.serviceCategory = :serviceCategory and u.isactive = true and isdeleted = false")
    fun findOneByContractAndServiceCategory(contractId: String, serviceCategory: ServiceCategory): Optional<Service>

    @Query("from Service u where u.assetId = :assetId and u.serviceCategory = :serviceCategory and u.isactive = true and isdeleted = false")
    fun findOneByAssetAndServiceCategory(assetId: String, serviceCategory: ServiceCategory): Optional<Service>

    @Query("from Service u where u.contractId = :contractId and u.isactive = true and isdeleted = false")
    fun findByContract(contractId: String): List<Service>

    @Query("from Service u where u.assetId = :assetId and u.isactive = true and isdeleted = false")
    fun findByAsset(assetId: String): List<Service>

    @Query("from Service u where u.isactive = true and isdeleted = false")
    fun listActiveService(): List<Service>

    @Modifying
    @Transactional
    @Query("update Service set isactive = false, isdeleted = true where id = :serviceId")
    fun deleteService(serviceId: String)

}
