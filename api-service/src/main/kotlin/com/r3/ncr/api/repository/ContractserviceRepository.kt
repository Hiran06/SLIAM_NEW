package com.r3.ncr.api.repository

import com.r3.ncr.api.model.Contractservice
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Modifying
import org.springframework.data.jpa.repository.Query
import org.springframework.stereotype.Repository
import org.springframework.transaction.annotation.Transactional
import java.util.*

@Repository
interface ContractserviceRepository : JpaRepository<Contractservice, String?>{

    fun findByServiceNbr(serviceNbr: String): Optional<Contractservice>

    fun findByContractId(contractId: String): List<Contractservice>

    @Query("select u from Contractservice u where u.isactive = true and isdeleted = false")
    fun listActiveContractservice(): List<Contractservice>

    @Modifying
    @Transactional
    @Query("update Contractservice set isdeleted = true where id = :serviceId")
    fun deleteContractservice(serviceId: String)

}
