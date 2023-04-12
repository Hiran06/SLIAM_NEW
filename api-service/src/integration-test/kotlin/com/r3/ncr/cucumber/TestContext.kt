package com.r3.ncr.cucumber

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

    lateinit var customerNbr: String
    lateinit var customerId: String

    lateinit var providerNbr: String
    lateinit var providerId: String

    lateinit var ncrSiteId: String
    lateinit var siteId: String


    lateinit var response: Response

}