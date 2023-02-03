package com.r3.manawan.cucumber.glue

import com.r3.manawan.api.dto.OriginatorDto
import com.r3.manawan.api.model.Originator
import com.r3.manawan.cucumber.TestContext
import io.cucumber.java.en.And
import io.cucumber.java.en.Then
import io.cucumber.java.en.When
import io.restassured.RestAssured
import io.restassured.http.ContentType
import io.restassured.http.Header
import io.restassured.response.Response
import java.util.Random
import java.util.UUID
import kotlin.math.absoluteValue
import org.junit.Assert
import org.junit.Assert.assertTrue
import org.slf4j.Logger
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Autowired

class OriginatorStepDefinitions {

    val logger: Logger = LoggerFactory.getLogger("OriginatorStepDefinitions")

    @Autowired
    lateinit var testContext: TestContext

    @Autowired
    lateinit var loginStepDefinitions: LoginStepDefinitions

    @And("a random originator name is selected")
    fun a_random_originator_name_is_selected() {
        testContext.originatorName = "originator-" + Random().nextInt().absoluteValue
    }

    @And("an originator exists with name {string}")
    fun originator_exists(originatorName: String) {
        loginStepDefinitions.login_onboarder_user()
        testContext.originatorName = originatorName
        val response = RestAssured
            .given()
            .contentType(ContentType.JSON)
            .header(Header("Authorization", "Bearer " + testContext.accessToken))
            .`when`()
            .get(testContext.apiUrl + "/originators/$originatorName")


        if (response.statusCode != 200) {
            originator_is_created()
        } else {
            val originator  = response.then().extract().body().`as`(Originator::class.java)
            testContext.originatorId = UUID.fromString(originator.id)
        }
    }

    private fun create_originator() : Response {
        return RestAssured
            .given()
            .contentType(ContentType.JSON)
            .header(Header("Authorization", "Bearer " + testContext.accessToken))
            .body(
                OriginatorDto(
                    originatorName = testContext.originatorName,
                    legalEntity = "originator",
                    country = "DE",
                    tradeRegisterNumber = "123",
                    licenceType = "licence",
                    regulator = "Reg",
                    address = "1 St, City",
                    legalRepresentative = "Mr BikeLeasing",
                    businessActivityType = "BikeLeasing",
                    incorporationDate = "01/01/01",
                    primaryPhone = "+555888555",
                    primaryEmail = "originator@originator.com"
                )
            )
            .`when`()
            .post(testContext.apiUrl + "/originators")
    }

    @When("an originator is created")
    fun originator_is_created() {
        logger.info("Creating originator " + testContext.originatorName)
        val response = create_originator()
        assertTrue(response.statusCode == 200)
        testContext.originatorId = response.then().extract().body().`as`(UUID::class.java)
    }

    @Then("an originator cannot be created")
    fun originator_cannot_be_created() {
        logger.info("Creating originator " + testContext.originatorName)
        val response = create_originator()
        assertTrue(response.statusCode != 200)
    }

    @Then("the originator is present in the list of originators")
    fun is_present_in_the_list_of_originators() {
        val originators = RestAssured
            .given()
            .contentType(ContentType.JSON)
            .header(Header("Authorization", "Bearer " + testContext.accessToken))
            .`when`()
            .get(testContext.apiUrl + "/originators").jsonPath().getList<String>("originatorName")
        Assert.assertTrue(originators.contains(testContext.originatorName))
    }

    @Then("the originator state is {string}")
    fun the_originator_state_is(state: String?) {
        val approvalStatus = RestAssured
            .given()
            .contentType(ContentType.JSON)
            .header(Header("Authorization", "Bearer " + testContext.accessToken))
            .`when`()
            .get(testContext.apiUrl + "/originators/" + testContext.originatorName).jsonPath().getString("approvalStatus")
        Assert.assertEquals(state, approvalStatus)
    }

    @When("the originator is approved")
    fun the_originator_is_approved() {
        logger.info("Looking up originator " + testContext.originatorName)
        val response = RestAssured
            .given()
            .contentType(ContentType.JSON)
            .header(Header("Authorization", "Bearer " + testContext.accessToken))
            .`when`()
            .get(testContext.apiUrl + "/originators/" + testContext.originatorName)
        val originatorId = response
            .jsonPath().getString("id")

        logger.info("Approving originator id " + originatorId)
        testContext.response = RestAssured
            .given()
            .contentType(ContentType.JSON)
            .header(Header("Authorization", "Bearer " + testContext.accessToken))
            .`when`()
            .post(testContext.apiUrl + "/originators/" + originatorId + "/approve")
    }
}
