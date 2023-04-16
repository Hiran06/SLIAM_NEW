package com.r3.ncr.api.events

import com.r3.ncr.api.config.SecurityRole
import com.r3.ncr.api.dto.ImportExecutionResponse
import com.r3.ncr.api.enums.FileType
import com.r3.ncr.api.enums.FileUploadStatus
import com.r3.ncr.api.model.FileUploadLog
import com.r3.ncr.api.service.AssetAuditService
import com.r3.ncr.api.service.FileUploadLogService
import com.r3.ncr.api.service.ImportExportService
import com.r3.ncr.api.utils.ImpexUtil
import org.slf4j.Logger
import org.slf4j.LoggerFactory
import org.springframework.context.ApplicationListener
import org.springframework.scheduling.annotation.Async
import org.springframework.stereotype.Component
import java.io.File

@Component
class AssetAuditEventListener(
    private val assetAuditService: AssetAuditService
) : ApplicationListener<AssetAuditEvent> {
    val logger: Logger = LoggerFactory.getLogger(AssetAuditEventListener::class.java)

    @Async
    override fun onApplicationEvent(event: AssetAuditEvent) {
        assetAuditService.auditSingleAsset(event.assetId)
    }
}
