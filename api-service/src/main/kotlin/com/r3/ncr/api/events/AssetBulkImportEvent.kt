package com.r3.ncr.api.events

import org.springframework.context.ApplicationEvent

class AssetBulkImportEvent(source: Any, val message: String) : ApplicationEvent(source)
