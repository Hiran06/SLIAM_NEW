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

    @Query("select cn from Contract cn where cn.id = :contractId")
    fun findByContractId(contractId: String): Contract?

    @Query("select cn from Contract cn")
    fun findAllContracts(): List<Contract>?

    @Query("select cn from Contract cn where cn.id in (:contractIds)")
    fun findAllByContractIds(contractIds: List<String>): List<Contract>?

    fun findByContractNbrAndContractModifier(contractNbr: String, contractModifier: String): Contract?

    @Query("from Contract u where u.isactive = true and isdeleted = false")
    fun listActiveContractWithPagination(pageable: Pageable): Page<Contract>

    @Query(
        value = """
            SELECT DISTINCT c.*
            FROM contracts c
            INNER JOIN services s ON s.contract_id = c.id
            WHERE s.asset_id = :assetId
              AND s.is_active = true
              AND s.is_deleted = false
              AND c.is_active = true
              AND c.is_deleted = false
        """,
        nativeQuery = true
    )
    fun findContractForAsset(assetId: String): List<Contract>
}
