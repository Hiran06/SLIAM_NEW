package com.r3.ncr.api.controller

import com.r3.ncr.api.dto.SiteDto
import io.restassured.RestAssured
import io.restassured.http.ContentType
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.util.Random
import java.util.UUID

class SiteControllerTest : BaseController() {

    fun createSiteDto(): SiteDto {
        return SiteDto(
            ncrSiteId = "SIT-"+Random().nextInt(),
            customer = UUID.randomUUID().toString(),
            name = "Site "+Random().nextInt()
        )
    }

    @Test
    fun should_no_authentication_fails() {
        RestAssured.given().`when`().get("/v1/sites").then().statusCode(200)
    }

    @Test
    fun should_create_site() {
        // Given & When
        val site = RestAssured.given().contentType(ContentType.JSON)
            //.auth().preemptive().oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole("ncr").build()))
            .body(createSiteDto())
            .post("/v1/sites")
            .then().log().all()
            .statusCode(200).extract().body().`as`(SiteDto::class.java)
        // Then
        assertNotNull(site)
    }

    @Test
    fun should_get_site() {
        // Given
        RestAssured.given().contentType(ContentType.JSON)
            //.auth().preemptive().oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole("ncr").build()))
            .body(createSiteDto())
            .post("/v1/sites")
            .then().log().all()
            .statusCode(200)
        // When
        val result = RestAssured.given()
            //.auth().preemptive().oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole("ncr").build()))
            .`when`()
            .get("/v1/sites")
            .then()
            .statusCode(200).extract().body().`as`(Array<SiteDto>::class.java)
        // Then
        assertTrue(result.isNotEmpty())
        //assertTrue(result[0].approvalStatus == ApprovalStatus.NotApproved)
    }

    @Test
    fun should_get_site_by_id_should_fail_because_does_not_exist() {
        // Given & When & Then
        RestAssured.given()
            //.auth().preemptive().oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole("ncr").build()))
            .`when`()
            .get("/v1/sites/"+UUID.randomUUID())
            .then()
            .statusCode(404)
    }

    @Test
    fun should_get_site_by_customer() {
        // Given
        val siteDto = createSiteDto()
        val customerId = "e4125-12g512w-54y7w32g14e12e"
        RestAssured.given().contentType(ContentType.JSON)
            //.auth().preemptive().oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole("ncr").build()))
            .body(siteDto.copy(customer = customerId))
            .post("/v1/sites")
            .then().log().all()
            .statusCode(200)
        // When
        val site = RestAssured.given()
            //.auth().preemptive().oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole("ncr").build()))
            .`when`()
            .get("/v1/sites/findByCustomer?customer=$customerId")
            .then()
            .statusCode(200).extract().body().`as`(Array<SiteDto>::class.java)
        // Then
        assertNotNull(site)
    }

    @Test
    fun should_delete_not_existing_site() {
        // Given & When & Then
        RestAssured.given()
            //.auth().preemptive().oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole("ncr").build()))
            .`when`()
            .delete("/v1/sites/${UUID.randomUUID()}")
            .then()
            .statusCode(404)
    }

    @Test
    fun should_delete_existing_site() {
        // Given
        val site = RestAssured.given().contentType(ContentType.JSON)
            //.auth().preemptive().oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole("ncr").build()))
            .body(createSiteDto())
            .post("/v1/sites")
            .then().log().all()
            .statusCode(200).extract().body().`as`(SiteDto::class.java)

        // When & Then
        RestAssured.given()
            //.auth().preemptive().oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole("ncr").build()))
            .`when`()
            .delete("/v1/sites/${site.id}")
            .then()
            .statusCode(200)
    }

    @Test
    fun should_update_existing_site() {
        // Given
        val siteDto = createSiteDto()

        val site = RestAssured.given().contentType(ContentType.JSON)
            //.auth().preemptive().oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole("ncr").build()))
            .body(siteDto)
            .post("/v1/sites")
            .then().log().all()
            .statusCode(200).extract().body().`as`(SiteDto::class.java)
        // When
        val result = RestAssured.given().contentType(ContentType.JSON)
            //.auth().preemptive().oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole("ncr").build()))
            .`when`()
            .body(siteDto.copy(name = "Site-001"))
            .put("/v1/sites/${site.id}")
            .then()
            .statusCode(200).extract().body().`as`(SiteDto::class.java)
        // Then
        assertNotNull(result)
        assertEquals("Site-001", result.name)
    }

    @Test
    fun should_update_not_existing_sites() {
        // Given & When & Then
        RestAssured.given().contentType(ContentType.JSON)
            //.auth().preemptive().oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole("ncr").build()))
            .`when`()
            .body(createSiteDto())
            .put("/v1/sites/${UUID.randomUUID()}")
            .then()
            .statusCode(404)
    }

}
