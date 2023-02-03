package com.r3.manawan.api.events

import org.springframework.context.ApplicationEvent

class MonthlyReport(source: Any, val message: String) : ApplicationEvent(source)
