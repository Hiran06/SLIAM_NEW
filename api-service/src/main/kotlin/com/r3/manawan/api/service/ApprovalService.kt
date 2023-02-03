package com.r3.manawan.api.service

import com.r3.manawan.api.model.Approval
import com.r3.manawan.api.repository.ApprovalRepository

interface ApprovalService {
    fun saveApproval(approval: Approval): Approval
    fun getById(id: String): Approval
    fun listApproval(): List<Approval>
}

class ApprovalServiceImpl(val approvalRepository: ApprovalRepository) : ApprovalService {

    override fun saveApproval(approval: Approval): Approval = approvalRepository.save(approval)

    override fun getById(id: String): Approval = approvalRepository.findById(id).orElseThrow {
        error("Approval with this id = $id does not exist")
    }

    override fun listApproval(): List<Approval> = approvalRepository.findAll()
}