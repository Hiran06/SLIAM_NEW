package com.r3.ncr.cucumber.glue

import com.r3.ncr.api.dto.CustomerDto
import com.r3.ncr.api.dto.SiteDto
import com.r3.ncr.api.model.enum.SiteStatus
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

class SiteStepDefinitions {

    val logger: Logger = LoggerFactory.getLogger("SiteStepDefinitions")

    @Autowired
    lateinit var loginStepDefinitions: LoginStepDefinitions

    @Autowired
    lateinit var customerStepDefinitions: CustomerStepDefinitions

    @Autowired
    lateinit var testContext: TestContext

    lateinit var ncrSiteId: String

    @And("a random ncrsite_id is selected")
    fun a_random_ncrsite_id_is_selected() {
        ncrSiteId = "ST-" + Random().nextInt().absoluteValue
        testContext.ncrSiteId = ncrSiteId
    }

    private fun create_site() : Response {
        return RestAssured
            .given()
            .contentType(ContentType.JSON)
            .header(Header("Authorization", "Bearer " + testContext.accessToken))
            .body(
                SiteDto(
                    ncrSiteId = ncrSiteId,
                    customer = CustomerDto(id = testContext.customerId),
                    name = "Site "+Random().nextInt(),
                    originalCorp = "TestCorp",
                    branchNo = "BR-745128",
                    siteStatus = SiteStatus.UnVerified,
                    sitePulse = true,
                    siteDuns = "Dn-325753",
                    addressLine1 = "Test Address Line 1",
                    addressLine2 = "Test Address Line 2",
                    city = "Test City",
                    state = "test state",
                    province = "Test Province",
                    postalCode = "37826561",
                    county = "testCounty",
                    country = "US",
                    geotag = listOf("13.552667", "-80.462257"),
                    serviceLocationCode = "SL-3985617",
                    siteUsage = "",
                    channelOrgCode = "ORG-3256",
                    sitePrefLang = "EN",
                    createdBy = "0",
                    updatedBy = "0",
                    createdAt = LocalDateTime.now(),
                    updatedAt = LocalDateTime.now()
                )
            )
            .`when`()
            .post(testContext.apiUrl + "/sites")
    }

    private fun update_site(siteName: String) : Response {
        val site = RestAssured
            .given()
            .contentType(ContentType.JSON)
            .header(Header("Authorization", "Bearer " + testContext.accessToken))
            .`when`()
            .get(testContext.apiUrl + "/sites/"+testContext.siteId)
            .then().log().all()
            .statusCode(200).extract().body().`as`(SiteDto::class.java)

        return RestAssured
            .given()
            .contentType(ContentType.JSON)
            .header(Header("Authorization", "Bearer " + testContext.accessToken))
            .body(
                site.copy (
                    name = siteName
                )
            )
            .`when`()
            .put(testContext.apiUrl + "/sites/"+testContext.siteId)
    }

    @When("a site is created")
    fun site_is_created() {
        logger.info("Creating site $ncrSiteId")
        val response = create_site()
        assertTrue(response.statusCode == 200)

        testContext.response = response
        testContext.siteId = testContext.response.jsonPath().getString("id")
    }

    @Then("a site cannot be created")
    fun site_cannot_be_created() {
        logger.info("Creating site $ncrSiteId")
        val response = create_site()
        assertTrue(response.statusCode != 200)
    }

    @Then("the site is present in the system")
    fun site_is_present_in_the_system() {
        val response = RestAssured
            .given()
            .contentType(ContentType.JSON)
            .header(Header("Authorization", "Bearer " + testContext.accessToken))
            .`when`()
            .get(testContext.apiUrl + "/sites/"+testContext.siteId)

        assertTrue(response.statusCode == 200)
    }

    @When("a site name is updated to {string}")
    fun update_site_name(siteName: String){
        logger.info("Updating site $ncrSiteId")
        val response = update_site(siteName)
        assertTrue(response.statusCode == 200)
    }

    @Then("the site name is {string}")
    fun the_site_name_is(siteName: String?) {
        val response = RestAssured
            .given()
            .contentType(ContentType.JSON)
            .header(Header("Authorization", "Bearer " + testContext.accessToken))
            .`when`()
            .get(testContext.apiUrl + "/sites/" + testContext.siteId)
        Assert.assertEquals(response.jsonPath().getString("name"), siteName)
    }

}

