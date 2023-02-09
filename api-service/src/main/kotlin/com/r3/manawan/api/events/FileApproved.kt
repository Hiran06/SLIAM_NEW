package com.r3.manawan.api.events

import org.springframework.context.ApplicationEvent

class FileApproved(source: Any, val message: String) : ApplicationEvent(source)
