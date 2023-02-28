package com.r3.ncr.api.repository

import com.r3.manawan.api.model.enum.FileType
import com.r3.ncr.api.model.Asset
import com.r3.ncr.api.model.FileUploadLog
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Modifying
import org.springframework.data.jpa.repository.Query
import org.springframework.stereotype.Repository
import org.springframework.transaction.annotation.Transactional
import java.util.*

@Repository
interface FileUploadLogRepository : JpaRepository<FileUploadLog, String?> {

    fun findAllByFileType(fileType: FileType): List<FileUploadLog>

}