package com.r3.ncr.api.controller

import com.r3.ncr.api.dto.ContractDto
import io.restassured.RestAssured
import io.restassured.http.ContentType
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.util.Random
import java.util.UUID

class SiteControllerTest : BaseController() {

    fun createContractDto(): ContractDto {
        return ContractDto(
            contractNbr = "CTR-"+Random().nextInt(),
            customer = UUID.randomUUID().toString(),
            ncrId = "NCR-"+Random().nextInt()
        )
    }

    @Test
    fun should_no_authentication_fails() {
        RestAssured.given().`when`().get("/v1/contracts").then().statusCode(200)
    }

    @Test
    fun should_create_contract() {
        // Given & When
        val contract = RestAssured.given().contentType(ContentType.JSON)
            //.auth().preemptive().oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole("ncr").build()))
            .body(createContractDto())
            .post("/v1/contracts")
            .then().log().all()
            .statusCode(200).extract().body().`as`(ContractDto::class.java)
        // Then
        assertNotNull(contract)
    }

    @Test
    fun should_get_contract() {
        // Given
        RestAssured.given().contentType(ContentType.JSON)
            //.auth().preemptive().oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole("ncr").build()))
            .body(createContractDto())
            .post("/v1/contracts")
            .then().log().all()
            .statusCode(200)
        // When
        val result = RestAssured.given()
            //.auth().preemptive().oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole("ncr").build()))
            .`when`()
            .get("/v1/contracts")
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
            //.auth().preemptive().oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole("ncr").build()))
            .`when`()
            .get("/v1/contracts/"+UUID.randomUUID())
            .then()
            .statusCode(404)
    }

    @Test
    fun should_get_contract_by_customer() {
        // Given
        val contractDto = createContractDto()
        val customerId = "e4125-12g512w-54y7w32g14e12e"
        RestAssured.given().contentType(ContentType.JSON)
            //.auth().preemptive().oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole("ncr").build()))
            .body(contractDto.copy(customer = customerId))
            .post("/v1/contracts")
            .then().log().all()
            .statusCode(200)
        // When
        val contract = RestAssured.given()
            //.auth().preemptive().oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole("ncr").build()))
            .`when`()
            .get("/v1/contracts/findByCustomer?customer=$customerId")
            .then()
            .statusCode(200).extract().body().`as`(Array<ContractDto>::class.java)
        // Then
        assertNotNull(contract)
    }

    @Test
    fun should_delete_not_existing_contract() {
        // Given & When & Then
        RestAssured.given()
            //.auth().preemptive().oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole("ncr").build()))
            .`when`()
            .delete("/v1/contracts/${UUID.randomUUID()}")
            .then()
            .statusCode(404)
    }

    @Test
    fun should_delete_existing_contract() {
        // Given
        val contract = RestAssured.given().contentType(ContentType.JSON)
            //.auth().preemptive().oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole("ncr").build()))
            .body(createContractDto())
            .post("/v1/contracts")
            .then().log().all()
            .statusCode(200).extract().body().`as`(ContractDto::class.java)

        // When & Then
        RestAssured.given()
            //.auth().preemptive().oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole("ncr").build()))
            .`when`()
            .delete("/v1/contracts/${contract.id}")
            .then()
            .statusCode(200)
    }

    @Test
    fun should_update_existing_contract() {
        // Given
        val contractDto = createContractDto()

        val contract = RestAssured.given().contentType(ContentType.JSON)
            //.auth().preemptive().oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole("ncr").build()))
            .body(contractDto)
            .post("/v1/contracts")
            .then().log().all()
            .statusCode(200).extract().body().`as`(ContractDto::class.java)
        // When
        val result = RestAssured.given().contentType(ContentType.JSON)
            //.auth().preemptive().oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole("ncr").build()))
            .`when`()
            .body(contractDto.copy(category = "ATM RELOCATION"))
            .put("/v1/contracts/${contract.id}")
            .then()
            .statusCode(200).extract().body().`as`(ContractDto::class.java)
        // Then
        assertNotNull(result)
        assertEquals("ATM RELOCATION", result.category)
    }

    @Test
    fun should_update_not_existing_contracts() {
        // Given & When & Then
        RestAssured.given().contentType(ContentType.JSON)
            //.auth().preemptive().oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole("ncr").build()))
            .`when`()
            .body(createContractDto())
            .put("/v1/contracts/${UUID.randomUUID()}")
            .then()
            .statusCode(404)
    }

}
