package com.r3.ncr.api.corda

import org.springframework.boot.context.properties.ConfigurationProperties
import org.springframework.stereotype.Component
import jakarta.annotation.PostConstruct

@Component
@ConfigurationProperties(prefix = "cors")
open class CorsConfig {
    var allowedOrigins: List<String> = emptyList()

    @PostConstruct
    fun logLoadedValues() {
        println(">>> Loaded CORS allowedOrigins: $allowedOrigins")
    }
}

