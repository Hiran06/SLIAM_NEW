package com.r3.ncr.api.events

import com.r3.ncr.api.enums.FileType
import org.springframework.context.ApplicationEventPublisher
import org.springframework.stereotype.Component

@Component
class EventPublisher(private val publisher: ApplicationEventPublisher) {
    fun publishImportEvent(fileLogId: String, fileType: FileType) {
        // Publishing event created by extending ApplicationEvent
        publisher.publishEvent(BulkImportEvent(this, fileLogId, fileType))
    }

    fun publishExportEvent(fileLogId: String, fileType: FileType, mcns: List<String>) {
        // Publishing event created by extending ApplicationEvent
        publisher.publishEvent(BulkExportEvent(this, fileLogId, fileType, mcns))
    }

    fun publishProcessPersistedImportEvent() {
        publisher.publishEvent(ProcessPersistedImportEvent(this))
    }

}