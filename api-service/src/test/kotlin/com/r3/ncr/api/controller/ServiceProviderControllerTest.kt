package com.r3.ncr.api.controller

import com.r3.ncr.api.config.SecurityRole
import com.r3.ncr.api.dto.ServiceProviderDto
import com.tngtech.keycloakmock.api.TokenConfig
import io.restassured.RestAssured
import io.restassured.http.ContentType
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.util.UUID

class ServiceProviderControllerTest : BaseController() {

    @Test
    fun should_no_authentication_fails() {
        RestAssured.given().`when`().get("/service-providers").then().statusCode(401)
    }

    @Test
    fun should_create_serviceprovider() {
        // Given & When
        val customer = RestAssured.given().contentType(ContentType.JSON)
            .auth().preemptive().oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole(SecurityRole.NCR_ADMIN.roleName).build()))
            .body(sampleServiceProviderDto())
            .post("/service-providers")
            .then().log().all()
            .statusCode(200).extract().body().`as`(ServiceProviderDto::class.java)
        // Then
        assertNotNull(customer)
    }

    @Test
    fun should_get_serviceprovider() {
        // Given
        RestAssured.given().contentType(ContentType.JSON)
            .auth().preemptive().oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole(SecurityRole.NCR_ADMIN.roleName).build()))
            .body(sampleServiceProviderDto())
            .post("/service-providers")
            .then().log().all()
            .statusCode(200)
        // When
        val result = RestAssured.given()
            .auth().preemptive().oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole(SecurityRole.NCR_ADMIN.roleName).build()))
            .`when`()
            .get("/service-providers")
            .then()
            .statusCode(200).extract().body().`as`(Array<ServiceProviderDto>::class.java)
        // Then
        assertTrue(result.isNotEmpty())
    }

    @Test
    fun should_get_serviceprovider_by_id_should_fail_because_does_not_exist() {
        // Given & When & Then
        RestAssured.given()
            .auth().preemptive().oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole(SecurityRole.NCR_ADMIN.roleName).build()))
            .`when`()
            .get("/service-providers/"+UUID.randomUUID())
            .then()
            .statusCode(404)
    }

    @Test
    fun should_delete_not_existing_serviceprovider() {
        // Given & When & Then
        RestAssured.given()
            .auth().preemptive().oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole(SecurityRole.NCR_ADMIN.roleName).build()))
            .`when`()
            .delete("/service-providers/${UUID.randomUUID()}")
            .then()
            .statusCode(404)
    }

    @Test
    fun should_delete_existing_serviceprovider() {
        // Given
        val customer = RestAssured.given().contentType(ContentType.JSON)
            .auth().preemptive().oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole(SecurityRole.NCR_ADMIN.roleName).build()))
            .body(sampleServiceProviderDto())
            .post("/service-providers")
            .then().log().all()
            .statusCode(200).extract().body().`as`(ServiceProviderDto::class.java)

        // When & Then
        RestAssured.given()
            .auth().preemptive().oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole(SecurityRole.NCR_ADMIN.roleName).build()))
            .`when`()
            .delete("/service-providers/${customer.id}")
            .then()
            .statusCode(200)
    }

    @Test
    fun should_update_existing_serviceprovider() {
        // Given
        val customerDto = sampleServiceProviderDto()

        val customer = RestAssured.given().contentType(ContentType.JSON)
            .auth().preemptive().oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole(SecurityRole.NCR_ADMIN.roleName).build()))
            .body(customerDto)
            .post("/service-providers")
            .then().log().all()
            .statusCode(200).extract().body().`as`(ServiceProviderDto::class.java)
        // When
        val result = RestAssured.given().contentType(ContentType.JSON)
            .auth().preemptive().oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole(SecurityRole.NCR_ADMIN.roleName).build()))
            .`when`()
            .body(customerDto.copy(providerName = "Test Provider 1"))
            .put("/service-providers/${customer.id}")
            .then()
            .statusCode(200).extract().body().`as`(ServiceProviderDto::class.java)
        // Then
        assertNotNull(result)
        assertEquals("Test Provider 1", result.providerName)
    }

    @Test
    fun should_update_not_existing_serviceproviders() {
        // Given & When & Then
        RestAssured.given().contentType(ContentType.JSON)
            .auth().preemptive().oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole(SecurityRole.NCR_ADMIN.roleName).build()))
            .`when`()
            .body(sampleServiceProviderDto())
            .put("/service-providers/${UUID.randomUUID()}")
            .then()
            .statusCode(404)
    }

}
