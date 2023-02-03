package com.r3.manawan.cucumber.glue

import com.r3.manawan.api.client.dto.PaymentDto
import com.r3.manawan.api.dto.InvestorDto
import com.r3.manawan.cucumber.TestContext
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

class InvestorStepDefinitions {

    val logger: Logger = LoggerFactory.getLogger("InvestorStepDefinitions")

    @Autowired
    lateinit var loginStepDefinitions: LoginStepDefinitions

    @Autowired
    lateinit var testContext: TestContext

    lateinit var investorName: String

    @And("a random investor name is selected")
    fun a_random_investor_name_is_selected() {
        investorName = "investor-" + Random().nextInt().absoluteValue
        testContext.investorName = investorName
    }

    private fun create_investor() : Response {
        return RestAssured
            .given()
            .contentType(ContentType.JSON)
            .header(Header("Authorization", "Bearer " + testContext.accessToken))
            .body(
                InvestorDto(
                    investorName,
                    "investor",
                    "DE",
                    "LEI123",
                    "low",
                    "100 High St",
                    "Mr Investor",
                    "+44123456789",
                    "investor@investor.com"
                )
            )
            .`when`()
            .post(testContext.apiUrl + "/investors")
    }

    @When("an investor is created")
    fun investor_is_created() {
        logger.info("Creating investor " + investorName)
        val response = create_investor()
        assertTrue(response.statusCode == 200)

        testContext.response = response
        testContext.investorId = testContext.response.jsonPath().getUUID("id")
    }

    @Then("an investor cannot be created")
    fun investor_cannot_be_created() {
        logger.info("Creating investor " + investorName)
        val response = create_investor()
        assertTrue(response.statusCode != 200)
    }

    @Then("the investor is present in the list of investors")
    fun is_present_in_the_list_of_investors() {
        val investors = RestAssured
            .given()
            .contentType(ContentType.JSON)
            .header(Header("Authorization", "Bearer " + testContext.accessToken))
            .`when`()
            .get(testContext.apiUrl + "/investors").jsonPath().getList<String>("investorName")
        Assert.assertTrue(investors.contains(investorName))
    }

    @Then("the investor state is {string}")
    fun the_investor_state_is(state: String?) {
        val response = RestAssured
            .given()
            .contentType(ContentType.JSON)
            .header(Header("Authorization", "Bearer " + testContext.accessToken))
            .`when`()
            .get(testContext.apiUrl + "/investors/" + investorName)
        val approvalStatus = response.jsonPath().getString("approvalStatus")
        Assert.assertEquals(state, approvalStatus)
    }

    @When("the investor is approved")
    fun the_investor_is_approved() {
        logger.info("Approving investor id " + testContext.investorId)
        testContext.response = RestAssured
            .given()
            .contentType(ContentType.JSON)
            .header(Header("Authorization", "Bearer " + testContext.accessToken))
            .`when`()
            .post(testContext.apiUrl + "/investors/" + testContext.investorId + "/approve")
    }

    @Given("an investor is created and approved")
    fun create_and_approve_investor() {
        loginStepDefinitions.login_onboarder_user()
        a_random_investor_name_is_selected()
        investor_is_created()
        loginStepDefinitions.login_approver_user()
        the_investor_is_approved()
    }

    @And("upfront fee is expected to be {double}")
    fun `check upfont fee`(expectedUpFrontFee: Double) {
        val payments = RestAssured
            .given()
            .contentType(ContentType.JSON)
            .header(Header("Authorization", "Bearer " + testContext.accessToken))
            .`when`()
            .get(testContext.apiUrl + "/payments?tokenId=${testContext.manawanToken}&type=PLATFORM_FEE_UPFRONT")
            .then().extract().body().`as`(Array<PaymentDto>::class.java)
        assertEquals(1, payments.size)
        assertEquals(expectedUpFrontFee, payments.single().scheduledAmount, 0.0)
    }

    @And("monthly fee is expected to be {double}")
    fun `check monthly running fee`(expectedRunningFee: Double) {
        val payments = RestAssured
            .given()
            .contentType(ContentType.JSON)
            .header(Header("Authorization", "Bearer " + testContext.accessToken))
            .`when`()
            .get(testContext.apiUrl + "/payments?tokenId=${testContext.manawanToken}&type=PLATFORM_MONTHLY_RUNNING_FEE")
            .then().extract().body().`as`(Array<PaymentDto>::class.java)
        assertEquals(1, payments.size)
        assertEquals(expectedRunningFee, payments.single().scheduledAmount, 0.0)
    }
}

