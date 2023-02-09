package com.r3.manawan.api.repository

import com.r3.manawan.api.model.Approval
import com.r3.manawan.api.model.FileStorage
import com.r3.manawan.api.model.enum.ApprovalStatus
import com.r3.manawan.api.model.enum.FileType
import com.r3.manawan.api.model.enum.Status
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Modifying
import org.springframework.data.jpa.repository.Query
import org.springframework.stereotype.Repository
import org.springframework.transaction.annotation.Transactional

@Repository
interface FileRepository : JpaRepository<FileStorage, String?> {
    @Modifying
    @Transactional
    @Query("update FileStorage set approval = :approval, approvalStatus = :approvalStatus where id = :fileId")
    fun approveBasisTokens(fileId: String, approval: Approval, approvalStatus: ApprovalStatus)

    fun findAllByFileType(fileType: FileType): List<FileStorage>

    @Modifying
    @Transactional
    @Query("update FileStorage set progressStatus = :progressStatus where id = :fileId")
    fun updateProgressStatus(fileId: String, progressStatus: Status)
}
