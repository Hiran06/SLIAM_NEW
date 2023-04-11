package com.r3.ncr.cucumber.glue

import com.r3.ncr.api.dto.ServiceProviderDto
import com.r3.ncr.api.model.ServiceProvider
import com.r3.ncr.cucumber.TestContext
import io.cucumber.java.en.And
import io.cucumber.java.en.Then
import io.cucumber.java.en.When
import io.restassured.RestAssured
import io.restassured.http.ContentType
import io.restassured.http.Header
import io.restassured.response.Response
import java.util.Random
import kotlin.math.absoluteValue
import org.junit.Assert
import org.junit.Assert.assertTrue
import org.slf4j.Logger
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Autowired
import java.time.LocalDateTime

class ServiceProviderStepDefinitions {

    val logger: Logger = LoggerFactory.getLogger("ServiceProviderStepDefinitions")

    @Autowired
    lateinit var loginStepDefinitions: LoginStepDefinitions

    @Autowired
    lateinit var testContext: TestContext

    lateinit var providerNbr: String

    @And("a random provider nbr is selected")
    fun a_random_provider_nbr_is_selected() {
        providerNbr = "SCT-" + Random().nextInt().absoluteValue
        testContext.providerNbr = providerNbr
    }

    private fun create_service_provider() : Response {
        return RestAssured
            .given()
            .contentType(ContentType.JSON)
            .header(Header("Authorization", "Bearer " + testContext.accessToken))
            .body(
                ServiceProviderDto(
                    providerNbr = providerNbr,
                    providerName = "Test Bank 1",
                    primaryEmail= "test@test.com",
                    primaryPhone = "+1 425 9525 42",
                    addressLine1 = "Test Address Line 1",
                    addressLine2 = "Test Address Line 2",
                    state = "California",
                    city = "",
                    province = "",
                    postalCode = "154125",
                    county = "TestCounty",
                    country = "US",
                    createdBy = "0",
                    createdAt = LocalDateTime.now(),
                    updatedAt = LocalDateTime.now(),
                    active = true
                )
            )
            .`when`()
            .post(testContext.apiUrl + "/service-providers")
    }

    private fun update_provider(providerName: String) : Response {
        val provider = RestAssured
            .given()
            .contentType(ContentType.JSON)
            .header(Header("Authorization", "Bearer " + testContext.accessToken))
            .`when`()
            .get(testContext.apiUrl + "/service-providers/"+testContext.providerId)
            .then().log().all()
            .statusCode(200).extract().body().`as`(ServiceProviderDto::class.java)

        return RestAssured
            .given()
            .contentType(ContentType.JSON)
            .header(Header("Authorization", "Bearer " + testContext.accessToken))
            .body(
                provider.copy (
                    providerName = providerName
                )
            )
            .`when`()
            .put(testContext.apiUrl + "/service-providers/"+testContext.providerId)
    }

    @When("a provider is created")
    fun provider_is_created() {
        logger.info("Creating provider $providerNbr")
        val response = create_service_provider()
        assertTrue(response.statusCode == 200)

        testContext.response = response
        testContext.providerId = testContext.response.jsonPath().getString("id")
    }

    @Then("a provider cannot be created")
    fun provider_cannot_be_created() {
        logger.info("Creating provider $providerNbr")
        val response = create_service_provider()
        assertTrue(response.statusCode != 200)
    }

    @Then("the provider is present in the system")
    fun provider_is_present_in_the_system() {
        val response = RestAssured
            .given()
            .contentType(ContentType.JSON)
            .header(Header("Authorization", "Bearer " + testContext.accessToken))
            .`when`()
            .get(testContext.apiUrl + "/service-providers/"+testContext.providerId)

        assertTrue(response.statusCode == 200)
    }

    @When("a provider name is updated to {string}")
    fun update_provider_name(providerName: String){
        logger.info("Updating provider $providerNbr")
        val response = update_provider(providerName)
        assertTrue(response.statusCode == 200)
    }

    @Then("the provider name is {string}")
    fun the_provider_name_is(providerName: String?) {
        val response = RestAssured
            .given()
            .contentType(ContentType.JSON)
            .header(Header("Authorization", "Bearer " + testContext.accessToken))
            .`when`()
            .get(testContext.apiUrl + "/service-providers/" + testContext.providerId)
        Assert.assertEquals(response.jsonPath().getString("providerName"), providerName)
    }

}

