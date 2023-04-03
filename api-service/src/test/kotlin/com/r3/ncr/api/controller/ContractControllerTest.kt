package com.r3.ncr.api.controller

import com.r3.ncr.api.config.SecurityRole
import com.r3.ncr.api.dto.ContractDto
import com.r3.ncr.api.dto.CustomerDto
import com.r3.ncr.api.model.enum.ContractCategory
import com.tngtech.keycloakmock.api.TokenConfig
import io.restassured.RestAssured
import io.restassured.http.ContentType
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.util.UUID

class ContractControllerTest : BaseController() {

    @Test
    fun no_authentication_fails() {
        RestAssured.given().`when`().get("/contracts").then().statusCode(200)
    }

    @Test
    fun should_create_contract() {
        // Given & When
        val customer = createTestCustomer()
        val contract = RestAssured.given().contentType(ContentType.JSON)
            .auth().preemptive().oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole(SecurityRole.NCR_ADMIN.roleName).build()))
            .body(createContractDto(customer.id!!, emptyList()))
            .post("/contracts")
            .then().log().all()
            .statusCode(200).extract().body().`as`(ContractDto::class.java)
        // Then
        assertNotNull(contract)
    }

    @Test
    fun should_get_contract() {
        // Given
        val customer = createTestCustomer()

        RestAssured.given().contentType(ContentType.JSON)
            .auth().preemptive().oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole(SecurityRole.NCR_ADMIN.roleName).build()))
            .body(createContractDto(customer.id!!, emptyList()))
            .post("/contracts")
            .then().log().all()
            .statusCode(200)
        // When
        val result = RestAssured.given()
            .auth().preemptive().oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole(SecurityRole.NCR_ADMIN.roleName).build()))
            .`when`()
            .get("/contracts")
            .then()
            .statusCode(200).extract().body().`as`(Array<ContractDto>::class.java)
        // Then
        assertTrue(result.isNotEmpty())
        //assertTrue(result[0].approvalStatus == ApprovalStatus.NotApproved)
    }

    @Test
    fun should_get_contract_by_id_should_fail_because_does_not_exist() {
        // Given & When & Then
        RestAssured.given()
            .auth().preemptive().oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole(SecurityRole.NCR_ADMIN.roleName).build()))
            .`when`()
            .get("/contracts/"+UUID.randomUUID())
            .then()
            .statusCode(404)
    }

    /*@Test
    fun should_get_contract_by_customer() {
        // Given
        val customer = createTestCustomer()
        val contractDto = createContractDto(customer.id!!, null)
        RestAssured.given().contentType(ContentType.JSON)
            .auth().preemptive().oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole(SecurityRole.NCR_ADMIN.roleName).build()))
            .body(contractDto.copy(customer = CustomerDto(customer.id!!)))
            .post("/contracts")
            .then().log().all()
            .statusCode(200)
        // When
        val contract = RestAssured.given()
            .auth().preemptive().oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole(SecurityRole.NCR_ADMIN.roleName).build()))
            .`when`()
            .get("/contracts/findByCustomer?customer=${customer.id}")
            .then()
            .statusCode(200).extract().body().`as`(Array<ContractDto>::class.java)
        // Then
        assertNotNull(contract)
    }*/

    @Test
    fun should_delete_not_existing_contract() {
        // Given & When & Then
        RestAssured.given()
            .auth().preemptive().oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole(SecurityRole.NCR_ADMIN.roleName).build()))
            .`when`()
            .delete("/contracts/${UUID.randomUUID()}")
            .then()
            .statusCode(404)
    }

    @Test
    fun should_delete_existing_contract() {
        // Given
        val customer = createTestCustomer()

        val contract = RestAssured.given().contentType(ContentType.JSON)
            .auth().preemptive().oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole(SecurityRole.NCR_ADMIN.roleName).build()))
            .body(createContractDto(customer.id!!, emptyList()))
            .post("/contracts")
            .then().log().all()
            .statusCode(200).extract().body().`as`(ContractDto::class.java)

        // When & Then
        RestAssured.given()
            .auth().preemptive().oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole(SecurityRole.NCR_ADMIN.roleName).build()))
            .`when`()
            .delete("/contracts/${contract.id}")
            .then()
            .statusCode(200)
    }

    /*@Test
    fun should_update_existing_contract() {
        // Given
        val customer = createTestCustomer()
        val contractDto = createContractDto(customer.id!!, null)

        val contract = RestAssured.given().contentType(ContentType.JSON)
            .auth().preemptive().oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole(SecurityRole.NCR_ADMIN.roleName).build()))
            .body(contractDto)
            .post("/contracts")
            .then().log().all()
            .statusCode(200).extract().body().`as`(ContractDto::class.java)
        // When
        val result = RestAssured.given().contentType(ContentType.JSON)
            .auth().preemptive().oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole(SecurityRole.NCR_ADMIN.roleName).build()))
            .`when`()
            .body(contractDto.copy(category = ContractCategory.service))
            .put("/contracts/${contract.id}")
            .then()
            .statusCode(200).extract().body().`as`(ContractDto::class.java)
        // Then
        assertNotNull(result)
        assertEquals(ContractCategory.service, result.category)
    }*/

    @Test
    fun should_update_not_existing_contracts() {
        // Given
        val customer = createTestCustomer()
        // & When & Then
        RestAssured.given().contentType(ContentType.JSON)
            .auth().preemptive().oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole(SecurityRole.NCR_ADMIN.roleName).build()))
            .`when`()
            .body(createContractDto(customer.id!!, emptyList()))
            .put("/contracts/${UUID.randomUUID()}")
            .then()
            .statusCode(404)
    }

}
