package com.r3.ncr.api.controller

import com.r3.ncr.api.config.SecurityRole
import com.r3.ncr.api.dto.CustomerDto
import com.tngtech.keycloakmock.api.TokenConfig
import io.restassured.RestAssured
import io.restassured.http.ContentType
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.util.Random
import java.util.UUID

class CustomerControllerTest : BaseController() {

    @Test
    fun should_no_authentication_fails() {
        //TODO:: Change this code once Authentication brought in place
        RestAssured.given().`when`().get("/customers").then().statusCode(200)
    }

    @Test
    fun should_create_customer() {
        // Given & When
        val customer = RestAssured.given().contentType(ContentType.JSON)
            .auth().preemptive().oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole(SecurityRole.NCR_ADMIN.roleName).build()))
            .body(createCustomerDto())
            .post("/customers")
            .then().log().all()
            .statusCode(200).extract().body().`as`(CustomerDto::class.java)
        // Then
        assertNotNull(customer)
    }

    @Test
    fun should_get_customer() {
        // Given
        RestAssured.given().contentType(ContentType.JSON)
            .auth().preemptive().oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole(SecurityRole.NCR_ADMIN.roleName).build()))
            .body(createCustomerDto())
            .post("/customers")
            .then().log().all()
            .statusCode(200)
        // When
        val result = RestAssured.given()
            .auth().preemptive().oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole(SecurityRole.NCR_ADMIN.roleName).build()))
            .`when`()
            .get("/customers")
            .then()
            .statusCode(200).extract().body().`as`(Array<CustomerDto>::class.java)
        // Then
        assertTrue(result.isNotEmpty())
    }

    @Test
    fun should_get_customer_by_id_should_fail_because_does_not_exist() {
        // Given & When & Then
        RestAssured.given()
            .auth().preemptive().oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole(SecurityRole.NCR_ADMIN.roleName).build()))
            .`when`()
            .get("/customers/"+UUID.randomUUID())
            .then()
            .statusCode(404)
    }

    @Test
    fun should_delete_not_existing_customer() {
        // Given & When & Then
        RestAssured.given()
            .auth().preemptive().oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole(SecurityRole.NCR_ADMIN.roleName).build()))
            .`when`()
            .delete("/customers/${UUID.randomUUID()}")
            .then()
            .statusCode(404)
    }

    @Test
    fun should_delete_existing_customer() {
        // Given
        val customer = RestAssured.given().contentType(ContentType.JSON)
            .auth().preemptive().oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole(SecurityRole.NCR_ADMIN.roleName).build()))
            .body(createCustomerDto())
            .post("/customers")
            .then().log().all()
            .statusCode(200).extract().body().`as`(CustomerDto::class.java)

        // When & Then
        RestAssured.given()
            .auth().preemptive().oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole(SecurityRole.NCR_ADMIN.roleName).build()))
            .`when`()
            .delete("/customers/${customer.id}")
            .then()
            .statusCode(200)
    }

    @Test
    fun should_update_existing_customer() {
        // Given
        val customerDto = createCustomerDto()

        val customer = RestAssured.given().contentType(ContentType.JSON)
            .auth().preemptive().oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole(SecurityRole.NCR_ADMIN.roleName).build()))
            .body(customerDto)
            .post("/customers")
            .then().log().all()
            .statusCode(200).extract().body().`as`(CustomerDto::class.java)
        // When
        val result = RestAssured.given().contentType(ContentType.JSON)
            .auth().preemptive().oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole(SecurityRole.NCR_ADMIN.roleName).build()))
            .`when`()
            .body(customerDto.copy(customerName = "Test Customer 1"))
            .put("/customers/${customer.id}")
            .then()
            .statusCode(200).extract().body().`as`(CustomerDto::class.java)
        // Then
        assertNotNull(result)
        assertEquals("Test Customer 1", result.customerName)
    }

    @Test
    fun should_update_not_existing_customers() {
        // Given & When & Then
        RestAssured.given().contentType(ContentType.JSON)
            .auth().preemptive().oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole(SecurityRole.NCR_ADMIN.roleName).build()))
            .`when`()
            .body(createCustomerDto())
            .put("/customers/${UUID.randomUUID()}")
            .then()
            .statusCode(404)
    }

}
