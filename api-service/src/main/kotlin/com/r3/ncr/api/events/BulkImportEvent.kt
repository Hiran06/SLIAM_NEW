package com.r3.ncr.api.events

import com.r3.ncr.api.enums.FileType
import org.springframework.context.ApplicationEvent

class BulkImportEvent(source: Any, val fileLogId: String, val importFileType: FileType) : ApplicationEvent(source)
