package com.r3.ncr.api.config

import org.springframework.beans.factory.annotation.Value
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.web.client.RestClient


@Configuration
open class RestClientConfig {

    //@Value("\${mcn-source-base-url}")
    val baseUrl: String = "https://ao.portal.ncratleos.com/api/"

    //@Value("\${mcn-source-api-key}")
    val apiKey: String = "q9kViruwGdFr7cGFgUuPEC3ucA6F3ufxJnUb"

    //@Value("\${mcn-source-api-key-service}")
    val service: String = "SLIAM"

    @Bean
    open fun restClient(): RestClient {
        return RestClient.builder()
            .baseUrl(baseUrl)
            .defaultHeader("Accept", "application/json")
            .defaultHeader("ao-api-key", apiKey)
            .defaultHeader("ao-api-key-service", service)
            .build()
    }
}