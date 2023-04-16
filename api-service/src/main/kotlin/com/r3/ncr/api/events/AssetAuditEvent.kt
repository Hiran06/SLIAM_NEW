package com.r3.ncr.api.events

import com.r3.ncr.api.enums.FileType
import org.springframework.context.ApplicationEvent

class AssetAuditEvent(source: Any, val assetId: String) : ApplicationEvent(source)
