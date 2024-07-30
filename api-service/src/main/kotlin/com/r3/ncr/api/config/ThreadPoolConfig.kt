package com.r3.ncr.api.config

import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.scheduling.annotation.EnableAsync
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor


@Configuration
@EnableAsync
open class ThreadPoolConfig {

    @Bean
    open fun threadPoolTaskExecutor(): ThreadPoolTaskExecutor? {
        val executor = ThreadPoolTaskExecutor()
        executor.corePoolSize = 5 // Minimum number of threads in the pool
        executor.maxPoolSize = 20 // Maximum number of threads in the pool
        executor.setQueueCapacity(500) // Queue capacity for pending tasks
        executor.threadNamePrefix = "AsyncTaskExecutor-" // Prefix for thread names
        executor.setWaitForTasksToCompleteOnShutdown(true) // Ensures tasks complete on shutdown
        executor.setAwaitTerminationSeconds(60) // Timeout for waiting for tasks to complete
        executor.initialize() // Initializes the thread pool
        return executor
    }
}