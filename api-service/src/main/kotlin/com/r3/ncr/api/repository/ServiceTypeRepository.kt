package com.r3.ncr.api.repository

import com.r3.ncr.api.model.AssetClassServiceMap
import com.r3.ncr.api.model.PIDMaster
import com.r3.ncr.api.model.ServiceCoverage
import com.r3.ncr.api.model.ServiceType
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Modifying
import org.springframework.data.jpa.repository.Query
import org.springframework.stereotype.Repository
import org.springframework.transaction.annotation.Transactional

@Repository
interface ServiceTypeRepository : JpaRepository<ServiceType, String?> {

    fun findByServiceNbr(serviceNbr: String): ServiceType?

    @Query("SELECT * FROM  service_types st WHERE st.service_nbr IN (:serviceNbrs)", nativeQuery = true)
    fun findByServiceNbrs(serviceNbrs: List<String>): List<ServiceType>

    @Query("select st.serviceNbr from ServiceType st where st.serviceType = 'SLM'")
    fun findSLMServices(): List<String>

    @Modifying
    @Transactional
    @Query("update ServiceType set isProcessed = :status")
    fun updateProcessedStatus(status: Boolean)


    fun findByIsProcessed(isProcessed: Boolean): List<ServiceType>

    @Modifying
    @Transactional
    @Query("delete from ServiceType where isProcessed = false")
    fun deleteUnprocessed()

    fun findByServiceNbrAndServiceType(serviceNbr: String, serviceType: String): ServiceType?
}