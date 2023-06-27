package com.r3.ncr.api.repository

import com.r3.ncr.api.model.Contract
import com.r3.ncr.cordapp.states.contract.ContractStatus
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.JpaSpecificationExecutor
import org.springframework.data.jpa.repository.Modifying
import org.springframework.data.jpa.repository.Query
import org.springframework.stereotype.Repository
import org.springframework.transaction.annotation.Transactional
import java.util.*

@Repository
interface ContractRepository : JpaRepository<Contract, String?>, JpaSpecificationExecutor<Contract> {

    @Query("select distinct cn from Contract cn LEFT JOIN FETCH cn.assets where cn.id = :contractId")
    fun findByContractId(contractId: String): Contract?

    fun findByContractNbrAndContractModifier(contractNbr: String, contractModifier: String): Contract?

    @Query("from Contract u where u.isactive = true and isdeleted = false")
    fun listActiveContractWithPagination(pageable: Pageable): Page<Contract>

    fun findByIdIn(ids: List<String>): List<Contract>?

    @Modifying
    @Transactional
    @Query("update Contract set ledgerId = :ledgerId where id = :contractId")
    fun setLedgerId(contractId: String, ledgerId: String)

    @Modifying
    @Transactional
    @Query("update Contract set status = :status where id = :contractId")
    fun updateStatus(contractId: String, status: ContractStatus)

}
