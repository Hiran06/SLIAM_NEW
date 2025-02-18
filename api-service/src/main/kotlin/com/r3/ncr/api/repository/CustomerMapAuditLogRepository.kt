package com.r3.ncr.api.repository

import com.r3.ncr.api.model.CustomerMapAuditLog
import com.r3.ncr.api.model.FileUploadLog
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.JpaSpecificationExecutor
import org.springframework.stereotype.Repository

@Repository
interface CustomerMapAuditLogRepository: JpaRepository<CustomerMapAuditLog, String?>,
    JpaSpecificationExecutor<CustomerMapAuditLog> {
}