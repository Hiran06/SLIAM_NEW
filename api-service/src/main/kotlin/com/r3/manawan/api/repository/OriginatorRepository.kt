package com.r3.manawan.api.repository

import com.r3.manawan.api.model.Approval
import com.r3.manawan.api.model.Originator
import com.r3.manawan.api.model.enum.ApprovalStatus
import java.util.Optional
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Modifying
import org.springframework.data.jpa.repository.Query
import org.springframework.stereotype.Repository
import org.springframework.transaction.annotation.Transactional

@Repository
interface OriginatorRepository : JpaRepository<Originator, String?> {

    fun findByOriginatorName(originatorName: String): Optional<Originator>

    @Query("""
        from Originator
        where (state = :state or :state is null)
        and (approvalStatus = :approvalStatus or :approvalStatus is null)
    """)
    fun findAllByStateAndApprovalStatus(state: String? = null, approvalStatus: ApprovalStatus? = null): List<Originator>

    @Modifying
    @Transactional
    @Query("update Originator set state = 'deleted' where id = :originatorId")
    fun deleteOriginator(originatorId: String)

    @Query("select o from Originator o where o.approval is null")
    fun listUnprovedOriginators(): List<Originator>

    @Modifying
    @Transactional
    @Query("update Originator set approval = :approval, approvalStatus = :approvalStatus where id = :originatorId")
    fun approveOriginator(originatorId: String, approval: Approval, approvalStatus: ApprovalStatus)
}
