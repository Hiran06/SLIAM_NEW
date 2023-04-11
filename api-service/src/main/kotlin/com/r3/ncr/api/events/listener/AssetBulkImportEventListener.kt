package com.r3.ncr.api.events.listener

import com.r3.ncr.api.enums.FileUploadStatus
import com.r3.ncr.api.events.AssetBulkImportEvent
import com.r3.ncr.api.repository.AssetRepository
import com.r3.ncr.api.service.AssetService
import com.r3.ncr.api.service.FileUploadLogService
import org.slf4j.Logger
import org.slf4j.LoggerFactory
import org.springframework.context.ApplicationListener
import org.springframework.scheduling.annotation.Async
import org.springframework.stereotype.Component

@Component
class AssetBulkImportEventListener(
    private val assetService: AssetService,
    private val assetRepository: AssetRepository,
    private val fileUploadLogService: FileUploadLogService
) : ApplicationListener<AssetBulkImportEvent> {
    val logger: Logger = LoggerFactory.getLogger(AssetBulkImportEventListener::class.java)

    @Async
    override fun onApplicationEvent(event: AssetBulkImportEvent) {
        val assets = assetRepository.findByFileId(event.message)
        for (asset in assets) {
            try {
                assetService.automatedAssetCreateUpdate(asset, asset.id!!)
            }catch (e: Exception){
                logger.error("Issue for on-ledger process of Asset", e)
            }
        }
        fileUploadLogService.updateProgressStatus(event.message, FileUploadStatus.Completed)
    }
}
