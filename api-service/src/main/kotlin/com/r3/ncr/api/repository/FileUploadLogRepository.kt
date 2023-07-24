package com.r3.ncr.api.repository

import com.r3.ncr.api.enums.FileType
import com.r3.ncr.api.enums.FileUploadStatus
import com.r3.ncr.api.model.FileUploadLog
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.JpaSpecificationExecutor
import org.springframework.data.jpa.repository.Lock
import org.springframework.data.jpa.repository.Modifying
import org.springframework.data.jpa.repository.Query
import org.springframework.stereotype.Repository
import org.springframework.transaction.annotation.Transactional
import javax.persistence.LockModeType

@Repository
interface FileUploadLogRepository : JpaRepository<FileUploadLog, String?>, JpaSpecificationExecutor<FileUploadLog> {

    fun findBySrcCheckSumAndFileType(srcCheckSum: String, fileType: FileType): List<FileUploadLog>?

    @Modifying
    @Transactional
    @Query("update FileUploadLog set progressStatus = :progressStatus, successCount=:successCount, failedCount=:failedCount, executionTime=:executionTime, summaryCheckSum=:summaryCheckSum where id = :fileId")
    fun updateProgressStatus(fileId: String, progressStatus: FileUploadStatus, successCount: Int, failedCount: Int, executionTime: Long = 0L, summaryCheckSum: String? = null)

    fun findByFileTypeAndProgressStatus(fileType: FileType, progressStatus: FileUploadStatus): List<FileUploadLog>

    fun findByProgressStatus(progressStatus: FileUploadStatus): List<FileUploadLog>

    @Modifying
    @Transactional
    @Query("update FileUploadLog set progressStatus = :progressStatus where id in (:fileIds)")
    fun updateProgressStatusByLogIds(fileIds: List<String>, progressStatus: FileUploadStatus)

}