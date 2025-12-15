package com.r3.ncr.api.events

import com.r3.ncr.api.enums.FileType
import org.springframework.context.ApplicationEvent

class BulkExportEvent(source: Any, val fileLogId: String, val importFileType: FileType, val mcns: List<String>) : ApplicationEvent(source)
