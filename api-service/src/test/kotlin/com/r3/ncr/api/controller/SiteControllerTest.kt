package com.r3.ncr.api.controller

import com.r3.ncr. api.config.SecurityRole
import com.r3.ncr.api.dto.SiteDto
import com.tngtech.keycloakmock.api.TokenConfig
import io.restassured.RestAssured
import io.restassured.http.ContentType
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.util.Random
import java.util.UUID

class SiteControllerTest : BaseController() {

    @Test
    fun should_no_authentication_fails() {
        RestAssured.given().`when`().get("/sites").then().statusCode(200)
    }

    @Test
    fun should_create_site() {
        // Given & When
        val customer = createTestCustomer()
        val site = RestAssured.given().contentType(ContentType.JSON)
            .auth().preemptive().oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole(SecurityRole.NCR_ADMIN.roleName).build()))
            .body(createSiteDto(customer.id!!))
            .post("/sites")
            .then().log().all()
            .statusCode(200).extract().body().`as`(SiteDto::class.java)
        // Then
        assertNotNull(site)
    }

    @Test
    fun should_get_site() {
        // Given
        val customer = createTestCustomer()
        RestAssured.given().contentType(ContentType.JSON)
            .auth().preemptive().oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole(SecurityRole.NCR_ADMIN.roleName).build()))
            .body(createSiteDto(customer.id!!))
            .post("/sites")
            .then().log().all()
            .statusCode(200)
        // When
        val result = RestAssured.given()
            .auth().preemptive().oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole(SecurityRole.NCR_ADMIN.roleName).build()))
            .`when`()
            .get("/sites")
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
            .auth().preemptive().oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole(SecurityRole.NCR_ADMIN.roleName).build()))
            .`when`()
            .get("/sites/"+UUID.randomUUID())
            .then()
            .statusCode(404)
    }

    @Test
    fun should_get_site_by_customer() {
        // Given
        val customer = createTestCustomer()
        val siteDto = createSiteDto(customer.id!!)
        RestAssured.given().contentType(ContentType.JSON)
            .auth().preemptive().oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole(SecurityRole.NCR_ADMIN.roleName).build()))
            .body(siteDto)
            .post("/sites")
            .then().log().all()
            .statusCode(200)
        // When
        val site = RestAssured.given()
            .auth().preemptive().oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole(SecurityRole.NCR_ADMIN.roleName).build()))
            .`when`()
            .get("/sites/findByCustomer?customer=${customer.id}")
            .then()
            .statusCode(200).extract().body().`as`(Array<SiteDto>::class.java)
        // Then
        assertNotNull(site)
    }

    @Test
    fun should_delete_not_existing_site() {
        // Given & When & Then
        RestAssured.given()
            .auth().preemptive().oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole(SecurityRole.NCR_ADMIN.roleName).build()))
            .`when`()
            .delete("/sites/${UUID.randomUUID()}")
            .then()
            .statusCode(404)
    }

    @Test
    fun should_delete_existing_site() {
        // Given
        val customer = createTestCustomer()
        val site = RestAssured.given().contentType(ContentType.JSON)
            .auth().preemptive().oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole(SecurityRole.NCR_ADMIN.roleName).build()))
            .body(createSiteDto(customer.id!!))
            .post("/sites")
            .then().log().all()
            .statusCode(200).extract().body().`as`(SiteDto::class.java)

        // When & Then
        RestAssured.given()
            .auth().preemptive().oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole(SecurityRole.NCR_ADMIN.roleName).build()))
            .`when`()
            .delete("/sites/${site.id}")
            .then()
            .statusCode(200)
    }

    @Test
    fun should_update_existing_site() {
        // Given
        val customer = createTestCustomer()
        val siteDto = createSiteDto(customer.id!!)

        val site = RestAssured.given().contentType(ContentType.JSON)
            .auth().preemptive().oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole(SecurityRole.NCR_ADMIN.roleName).build()))
            .body(siteDto)
            .post("/sites")
            .then().log().all()
            .statusCode(200).extract().body().`as`(SiteDto::class.java)
        // When
        val result = RestAssured.given().contentType(ContentType.JSON)
            .auth().preemptive().oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole(SecurityRole.NCR_ADMIN.roleName).build()))
            .`when`()
            .body(siteDto.copy(name = "Site-001"))
            .put("/sites/${site.id}")
            .then()
            .statusCode(200).extract().body().`as`(SiteDto::class.java)
        // Then
        assertNotNull(result)
        assertEquals("Site-001", result.name)
    }

    @Test
    fun should_update_not_existing_sites() {
        // Given & When & Then
        val customer = createTestCustomer()

        RestAssured.given().contentType(ContentType.JSON)
            .auth().preemptive().oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole(SecurityRole.NCR_ADMIN.roleName).build()))
            .`when`()
            .body(createSiteDto(customer.id!!))
            .put("/sites/${UUID.randomUUID()}")
            .then()
            .statusCode(404)
    }

}
