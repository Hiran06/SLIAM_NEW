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

    @Given("an admin user is logged in")
    @When("an admin user logs in")
    fun login_admin_user() {
        testContext.response = loginUser("ncr-admin", "password")
    }

    @Given("an AIFM user is logged in")
    fun login_aifm_user() {
        testContext.response = loginUser("aifm-user", "password")
    }

    @And("an investor user is logged in")
    fun login_investor_user() {
        testContext.response = loginUser("investora-user1", "password")
    }

    @Given("an onboarder user is logged in")
    @When("an onboarder user logs in")
    fun login_onboarder_user() {
        testContext.response = loginUser("ncr-onboarder", "password")
    }

    @Given("an approver user is logged in")
    @When("an approver user logs in")
    fun login_approver_user() {
        testContext.response = loginUser("ncr-approver", "password")
    }

    @Given("a ncr asset originator approver user is logged in")
    @When("a ncr asset originator approver user logs in")
    fun login_ncr_asset_originator_approver_user() {
        testContext.response = RestAssured
            .given()
            .contentType(ContentType.JSON)
            .body(LoginDto("originatora-user2", "password"))
            .`when`()
            .post(testContext.apiUrl + "/login")

        testContext.accessToken = testContext.response.jsonPath().getString("access_token")
        testContext.refreshToken = testContext.response.jsonPath().getString("refresh_token")
    }

    @Given("a ncr token manager user is logged in")
    @When("a ncr token manager user logs in")
    fun login_ncr_token_manager() {
        testContext.response = loginUser("ncr-token-manager", "password")
    }

    @Given("an originator user is logged in")
    @When("an originator user logs in")
    fun login_originator() {
        testContext.response = loginUser("originatora-user1", "password")
    }

    @When("an admin user logs in with a bad password")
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
