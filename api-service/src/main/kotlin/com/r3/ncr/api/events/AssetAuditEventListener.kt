package com.r3.ncr.api.events

import com.r3.ncr.api.service.AssetAuditService
import org.slf4j.Logger
import org.slf4j.LoggerFactory
import org.springframework.context.ApplicationListener
import org.springframework.scheduling.annotation.Async
import org.springframework.stereotype.Component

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
