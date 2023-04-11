package com.r3.ncr.cucumber.glue

import com.r3.ncr.api.dto.CustomerDto
import com.r3.ncr.cucumber.TestContext
import io.cucumber.java.en.And
import io.cucumber.java.en.Given
import io.cucumber.java.en.Then
import io.cucumber.java.en.When
import io.restassured.RestAssured
import io.restassured.http.ContentType
import io.restassured.http.Header
import io.restassured.response.Response
import java.util.Random
import kotlin.math.absoluteValue
import org.junit.Assert
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.slf4j.Logger
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Autowired
import java.time.LocalDateTime

class BulkImportStepDefinitions {

    val logger: Logger = LoggerFactory.getLogger("BulkImportStepDefinitions")

    @Autowired
    lateinit var loginStepDefinitions: LoginStepDefinitions

    @Autowired
    lateinit var testContext: TestContext


}

