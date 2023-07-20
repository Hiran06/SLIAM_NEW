package com.r3.ncr.api.events

import org.springframework.context.ApplicationEvent

class ProcessPersistedImportEvent(source: Any) : ApplicationEvent(source)
