package com.r3.ncr.api.repository

import com.r3.ncr.api.model.Contract
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Modifying
import org.springframework.data.jpa.repository.Query
import org.springframework.stereotype.Repository
import org.springframework.transaction.annotation.Transactional
import java.util.*

@Repository
interface ContractRepository : JpaRepository<Contract, String?>{

    fun findByContractNbr(contractNbr: String): Optional<Contract>

    fun findByCustomerId(customerId: String): List<Contract>

    @Query("select u from Contract u where u.isactive = true and isdeleted = false")
    fun listActiveContract(): List<Contract>

    @Modifying
    @Transactional
    @Query("update Contract set isdeleted = true where id = :contractId")
    fun deleteContract(contractId: String)

}
