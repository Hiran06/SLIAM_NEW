package com.r3.ncr.api.events

import com.r3.ncr.api.enums.FileType
import org.springframework.context.ApplicationEventPublisher
import org.springframework.stereotype.Component

@Component
class Publisher(private val publisher: ApplicationEventPublisher) {
    fun publishEvent(name: String?, fileType: FileType) {
        // Publishing event created by extending ApplicationEvent
        when(fileType) {
            FileType.asset -> publisher.publishEvent(AssetBulkImportEvent(this, name!!))
            FileType.contract -> publisher.publishEvent(ContractBulkImportEvent(this, name!!))
            else -> {}
        }
    }
}