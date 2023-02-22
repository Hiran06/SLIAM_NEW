package com.r3.manawan.api.events

import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import java.util.concurrent.Executor
import java.util.concurrent.Executors

@Configuration
open class AsynchronousSpringEventsConfig {

    @Bean
    open fun taskExecutor(): Executor {
        return Executors.newCachedThreadPool()
    }
}