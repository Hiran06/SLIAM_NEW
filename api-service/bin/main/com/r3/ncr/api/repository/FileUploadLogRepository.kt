package com.r3.ncr.api.repository

import com.r3.ncr.api.enums.FileType
import com.r3.ncr.api.model.FileUploadLog
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.stereotype.Repository

@Repository
interface FileUploadLogRepository : JpaRepository<FileUploadLog, String?> {

    fun findAllByFileType(fileType: FileType): List<FileUploadLog>

}