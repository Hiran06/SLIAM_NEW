package com.r3.manawan.api.repository

import com.r3.manawan.api.model.Approval
import com.r3.manawan.api.model.Investor
import com.r3.manawan.api.model.enum.ApprovalStatus
import java.util.Optional
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Modifying
import org.springframework.data.jpa.repository.Query
import org.springframework.stereotype.Repository
import org.springframework.transaction.annotation.Transactional

@Repository
interface InvestorRepository : JpaRepository<Investor, String?> {

    fun findByInvestorName(investorName: String): Optional<Investor>

    @Query("""
        from Investor
        where (state = :state or :state is null)
        and (approvalStatus = :approvalStatus or :approvalStatus is null)
    """)
    fun findAllByStateAndApprovalStatus(state: String? = null, approvalStatus: ApprovalStatus? = null): List<Investor>

    @Modifying
    @Transactional
    @Query("update Investor set state = 'deleted' where id = :investorId")
    fun deleteInvestor(investorId: String)

    @Query("select i from Investor i where i.approval is null")
    fun listUnprovedInvestors(): List<Investor>

    @Modifying
    @Transactional
    @Query("update Investor set approval = :approval, approvalStatus = :approvalStatus where id = :investorId")
    fun approveInvestor(investorId: String, approval: Approval, approvalStatus: ApprovalStatus)
}
