package com.r3.ncr.cucumber.glue

import com.r3.ncr.api.dto.LoginDto
import com.r3.ncr.api.dto.RefreshTokenDto
import com.r3.ncr.cucumber.TestContext
import io.cucumber.java.en.And
import io.cucumber.java.en.Given
import io.cucumber.java.en.Then
import io.cucumber.java.en.When
import io.restassured.RestAssured
import io.restassured.http.ContentType
import io.restassured.response.Response
import org.junit.Assert
import org.springframework.beans.factory.annotation.Autowired

class LoginStepDefinitions {

    @Autowired
    lateinit var testContext: TestContext

    @Given("no user is logged in")
    fun not_logged_in() {
        // NOP
    }

    private fun loginUser(username: String, password: String) : Response {
        println("API URL: ${testContext.apiUrl}")
        val response =  RestAssured
            .given()
            .contentType(ContentType.JSON)
            .body(LoginDto(username, password))
            .`when`()
            .post(testContext.apiUrl + "/login")

        testContext.accessToken = response.jsonPath().getString("access_token")
        testContext.refreshToken = response.jsonPath().getString("refresh_token")
        return response
    }

    @Given("a ncr admin user is logged in")
    @When("a ncr admin user logs in")
    fun login_admin_user() {
        testContext.response = loginUser("ncr-admin", "password")
    }

    @And("a customer user is logged in")
    fun login_customer_user() {
        testContext.response = loginUser("customer-user1", "password")
    }

    @When("a ncr admin user logs in with a invalid credential")
    fun login_admin_with_bad_password() {
        testContext.response = RestAssured
            .given()
            .contentType(ContentType.JSON)
            .body(LoginDto("ncr-admin", "foo"))
            .`when`()
            .post(testContext.apiUrl + "/login")
    }

    @And("valid access and refresh tokens are returned")
    fun check_tokens() {
        Assert.assertNotNull(testContext.accessToken, "Access token is null")
        Assert.assertNotNull(testContext.refreshToken, "refresh token is null")
    }

    @Then("the refresh token can be used to get another access token")
    fun the_refresh_token_can_be_used_to_get_another_access_token() {
        val response = RestAssured
            .given()
            .contentType(ContentType.JSON)
            .body(RefreshTokenDto(testContext.refreshToken))
            .`when`()
            .post(testContext.apiUrl + "/refreshAccessToken")
        testContext.accessToken = response.jsonPath().getString("access_token")
        testContext.refreshToken = response.jsonPath().getString("refresh_token")
    }
}
