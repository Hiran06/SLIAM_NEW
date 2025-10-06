package com.r3.ncr.api.service

import org.slf4j.Logger
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service
import org.springframework.web.client.RestClient
import org.springframework.web.client.RestClientResponseException

@Service
open class ApiService(
    private val restClient: RestClient
){
    companion object {
        val logger: Logger = LoggerFactory.getLogger(ApiService::class.java)
    }

    fun getData(uri: String, email: String): String? {
        try {
            return restClient.get()
                .uri("/data")
                .retrieve()
                .body(String::class.java)
        } catch (e: RestClientResponseException) {
            logger.error("Error: " + e.statusCode + " - " + e.responseBodyAsString)
            return null
        }
    }
}