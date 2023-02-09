package com.r3.manawan.api.events

import com.r3.manawan.api.model.enum.FileType
import org.springframework.context.ApplicationEventPublisher
import org.springframework.stereotype.Component

@Component
class Publisher(private val publisher: ApplicationEventPublisher) {
    fun publishEvent(name: String?, fileType: FileType) {
        // Publishing event created by extending ApplicationEvent
        when(fileType) {
            FileType.WeeklyCreationReport -> publisher.publishEvent(FileApproved(this, name!!))
            FileType.MonthlyUpdateReport -> publisher.publishEvent(MonthlyReport(this, name!!))
        }
    }
}