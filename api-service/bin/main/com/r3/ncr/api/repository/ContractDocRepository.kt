package com.r3.ncr.api.repository

import com.r3.ncr.api.model.ContractDoc
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Modifying
import org.springframework.data.jpa.repository.Query
import org.springframework.stereotype.Repository
import org.springframework.transaction.annotation.Transactional
import java.util.*

@Repository
interface ContractDocRepository : JpaRepository<ContractDoc, String?> {

    fun findByContract(contractId: String): List<ContractDoc>

    @Query("from ContractDoc u where u.contract.id = :contractId and u.isactive = true and isdeleted = false")
    fun listActiveContractDoc(contractId: String): List<ContractDoc>

    @Modifying
    @Transactional
    @Query("update ContractDoc set isdeleted = true, isactive = false where id = :lookupId")
    fun deleteContractDoc(lookupId: String)

}
