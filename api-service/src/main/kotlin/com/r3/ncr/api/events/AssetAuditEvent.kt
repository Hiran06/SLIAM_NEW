package com.r3.ncr.api.events

import org.springframework.context.ApplicationEvent

class AssetAuditEvent(source: Any, val assetId: String) : ApplicationEvent(source)
