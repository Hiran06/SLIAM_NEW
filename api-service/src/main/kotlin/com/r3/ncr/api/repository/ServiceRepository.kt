package com.r3.ncr.api.repository

import com.r3.ncr.api.model.Service
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Modifying
import org.springframework.data.jpa.repository.Query
import org.springframework.stereotype.Repository
import org.springframework.transaction.annotation.Transactional
import java.util.*

@Repository
interface ServiceRepository : JpaRepository<Service, String?>{

    fun findByServiceNbr(serviceNbr: String): Optional<Service>

    fun findByContract(contractId: String): List<Service>

    @Query("select u from Service u where u.isactive = true and isdeleted = false")
    fun listActiveContractservice(): List<Service>

    @Modifying
    @Transactional
    @Query("update Service set isdeleted = true where id = :serviceId")
    fun deleteContractservice(serviceId: String)

}
