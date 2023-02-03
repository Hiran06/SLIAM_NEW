package com.r3.manawan.cucumber

import io.restassured.RestAssured
import io.restassured.filter.log.RequestLoggingFilter
import io.restassured.filter.log.ResponseLoggingFilter
import io.restassured.response.Response
import java.util.UUID
import org.springframework.beans.factory.annotation.Value
import org.springframework.stereotype.Component

@Component
class TestContext {

    init {
        RestAssured.filters(RequestLoggingFilter(), ResponseLoggingFilter())
    }

    @Value("\${int-test-api-url}")
    val apiUrl = "http://localhost:8080"

    lateinit var accessToken: String
    lateinit var refreshToken: String

    lateinit var investorName: String
    lateinit var investorId: UUID

    lateinit var manawanToken: UUID
    lateinit var manawanToken1: UUID
    lateinit var manawanToken2: UUID
    lateinit var payment: UUID
    lateinit var basisTokenUploadFile: String

    lateinit var originatorName: String
    lateinit var originatorId: UUID

    lateinit var response: Response
}