package com.r3.ncr.api.config

import org.springframework.beans.factory.annotation.Value
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.web.client.RestClient


@Configuration
class RestClientConfig {

    @Value("\${mcn-source-base-url}")
    private val baseUrl = ""

    @Value("\${mcn-source-api-key}")
    private val apiKey = ""

    @Value("\${mcn-source-api-key-service}")
    private val service = "SLIAM"

    @Bean
    fun restClient(): RestClient {
        return RestClient.builder()
            .baseUrl(baseUrl)
            .defaultHeader("Accept", "application/json")
            .defaultHeader("ao-api-key", apiKey)
            .defaultHeader("ao-api-key-service", service)
            .build()
    }
}