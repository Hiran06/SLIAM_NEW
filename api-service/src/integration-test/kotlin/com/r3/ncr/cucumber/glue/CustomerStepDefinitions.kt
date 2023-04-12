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

class CustomerStepDefinitions {

    val logger: Logger = LoggerFactory.getLogger("CustomerStepDefinitions")

    @Autowired
    lateinit var loginStepDefinitions: LoginStepDefinitions

    @Autowired
    lateinit var testContext: TestContext

    lateinit var customerNbr: String

    @And("a random customer nbr is selected")
    fun a_random_customer_nbr_is_selected() {
        customerNbr = "CUST-" + Random().nextInt().absoluteValue
        testContext.customerNbr = customerNbr
    }

    private fun create_customer() : Response {
        return RestAssured
            .given()
            .contentType(ContentType.JSON)
            .header(Header("Authorization", "Bearer " + testContext.accessToken))
            .body(
                CustomerDto(
                    customerNbr = customerNbr,
                    customerName = "Test Bank 1",
                    contactPerson = "Test",
                    primaryEmail= "test@test.com",
                    primaryPhone = "+1 425 9525 42",
                    hqAddressline1 = "Test Address Line 1",
                    hqAddressline2 = "Test Address Line 2",
                    hqState = "California",
                    hqCity = "",
                    hqProvince = "",
                    hqPostalcode = "154125",
                    hqCounty = "TestCounty",
                    hqCountry = "US",
                    createdBy = "0",
                    createdAt = LocalDateTime.now(),
                    updatedAt = LocalDateTime.now(),
                    active = true
                )
            )
            .`when`()
            .post(testContext.apiUrl + "/customers")
    }

    private fun update_customer(customerName: String) : Response {
        val customer = RestAssured
            .given()
            .contentType(ContentType.JSON)
            .header(Header("Authorization", "Bearer " + testContext.accessToken))
            .`when`()
            .get(testContext.apiUrl + "/customers/"+testContext.customerId)
            .then().log().all()
            .statusCode(200).extract().body().`as`(CustomerDto::class.java)

        return RestAssured
            .given()
            .contentType(ContentType.JSON)
            .header(Header("Authorization", "Bearer " + testContext.accessToken))
            .body(
                customer.copy (
                    customerName = customerName
                )
            )
            .`when`()
            .put(testContext.apiUrl + "/customers/"+testContext.customerId)
    }

    @When("a customer is created")
    fun customer_is_created() {
        logger.info("Creating customer $customerNbr")
        val response = create_customer()
        assertTrue(response.statusCode == 200)

        testContext.response = response
        testContext.customerId = testContext.response.jsonPath().getString("id")
    }

    @Then("a customer cannot be created")
    fun customer_cannot_be_created() {
        logger.info("Creating customer $customerNbr")
        val response = create_customer()
        assertTrue(response.statusCode != 200)
    }

    @Then("the customer is present in the system")
    fun customer_is_present_in_the_system() {
        val response = RestAssured
            .given()
            .contentType(ContentType.JSON)
            .header(Header("Authorization", "Bearer " + testContext.accessToken))
            .`when`()
            .get(testContext.apiUrl + "/customers/"+testContext.customerId)

        assertTrue(response.statusCode == 200)
    }

    @When("a customer name is updated to {string}")
    fun update_customer_name(customerName: String){
        logger.info("Updating customer $customerNbr")
        val response = update_customer(customerName)
        assertTrue(response.statusCode == 200)
    }

    @Then("the customer name is {string}")
    fun the_customer_name_is(customerName: String?) {
        val response = RestAssured
            .given()
            .contentType(ContentType.JSON)
            .header(Header("Authorization", "Bearer " + testContext.accessToken))
            .`when`()
            .get(testContext.apiUrl + "/customers/" + testContext.customerId)
        Assert.assertEquals(response.jsonPath().getString("customerName"), customerName)
    }

}

