package com.r3.manawan.cucumber.glue

import com.r3.manawan.cucumber.TestContext
import io.cucumber.java.en.And
import io.cucumber.java.en.Then
import io.restassured.RestAssured
import io.restassured.filter.log.RequestLoggingFilter
import io.restassured.filter.log.ResponseLoggingFilter
import io.restassured.response.Response
import org.junit.Assert
import org.springframework.beans.factory.annotation.Autowired

open class CommonStepDefinitions {

    @Autowired
    lateinit var context: TestContext

    lateinit var response: Response

    @Then("the call is successful")
    fun check_successful_status_code() {
        context.response.then().statusCode(200)
    }

    @Then("the call is not successful")
    fun check_failed_status_code() {
        Assert.assertNotEquals(200, context.response.statusCode())
    }

    @And("wait for {int} seconds")
    fun sleep(secs: Int) {
        Thread.sleep((secs * 1000).toLong())
    }

}

