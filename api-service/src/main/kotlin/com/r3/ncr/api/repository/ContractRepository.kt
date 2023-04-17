package com.r3.ncr.api.repository

import com.r3.ncr.api.model.Asset
import com.r3.ncr.api.model.Contract
import com.r3.ncr.api.model.Customer
import com.r3.ncr.cordapp.states.asset.AssetStatus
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

    fun findByContractNbr(contractNbr: String): Optional<Contract>

    @Query("from Contract u where u.isactive = true and isdeleted = false")
    fun listActiveContractWithPagination(pageable: Pageable): Page<Contract>

    @Query("select u.customer from Contract u where u.id = :contractId")
    fun getCustomerByContractId(contractId: String): Customer

    fun findByIdIn(ids: List<String>): List<Contract>?

    @Modifying
    @Transactional
    @Query("update Contract set isactive = false, isdeleted = true where id = :contractId")
    fun deleteContract(contractId: String)

    @Modifying
    @Transactional
    @Query("update Contract set ledgerId = :ledgerId where id = :contractId")
    fun setLedgerId(contractId: String, ledgerId: String)

    @Modifying
    @Transactional
    @Query("update Contract set status = :status where id = :contractId")
    fun updateStatus(contractId: String, status: ContractStatus)

}
