package com.r3.ncr.api.events

import org.springframework.context.ApplicationEvent

class ContractBulkImportEvent(source: Any, val message: String) : ApplicationEvent(source)
