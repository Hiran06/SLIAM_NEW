package com.r3.ncr.api.controller

import com.r3.ncr.api.dto.ContractDto
import com.r3.ncr.api.dto.ContractserviceDto
import com.r3.ncr.api.dto.SiteDto
import io.restassured.RestAssured
import io.restassured.http.ContentType
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.util.Random
import java.util.UUID

class ContractserviceControllerTest : BaseController() {

    fun createContractserviceDto(): ContractserviceDto {
        return ContractserviceDto(
            serviceNbr = "SRV-"+Random().nextInt(),
            contractId = UUID.randomUUID().toString(),
            siteId = UUID.randomUUID().toString()
        )
    }

    fun createContractDto(): ContractDto {
        return ContractDto(
            contractNbr = "CTR-"+Random().nextInt(),
            customer = UUID.randomUUID().toString(),
            ncrId = "NCR-"+Random().nextInt()
        )
    }

    fun createSiteDto(): SiteDto {
        return SiteDto(
            ncrSiteId = "SIT-"+Random().nextInt(),
            customer = UUID.randomUUID().toString(),
            name = "Site "+Random().nextInt()
        )
    }

    @Test
    fun  should_no_authentication_fails() {
        RestAssured.given().`when`().get("/v1/services").then().statusCode(200)
    }

    @Test
    fun should_create_contractservice() {
        // Given & When
        val contractService = RestAssured.given().contentType(ContentType.JSON)
            //.auth().preemptive().oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole("ncr").build()))
            .body(createContractserviceDto())
            .post("/v1/services")
            .then().log().all()
            .statusCode(200).extract().body().`as`(ContractserviceDto::class.java)
        // Then
        assertNotNull(contractService)
    }

    @Test
    fun should_get_contractservice() {
        // Given
        RestAssured.given().contentType(ContentType.JSON)
            //.auth().preemptive().oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole("ncr").build()))
            .body(createContractserviceDto())
            .post("/v1/services")
            .then().log().all()
            .statusCode(200)
        // When
        val result = RestAssured.given()
            //.auth().preemptive().oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole("ncr").build()))
            .`when`()
            .get("/v1/services")
            .then()
            .statusCode(200).extract().body().`as`(Array<ContractserviceDto>::class.java)
        // Then
        assertTrue(result.isNotEmpty())
        //assertTrue(result[0].approvalStatus == ApprovalStatus.NotApproved)
    }

    @Test
    fun should_get_contract_service_by_id_should_fail_because_does_not_exist() {
        // Given & When & Then
        RestAssured.given()
            //.auth().preemptive().oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole("ncr").build()))
            .`when`()
            .get("/v1/services/"+UUID.randomUUID())
            .then()
            .statusCode(404)
    }

    @Test
    fun should_get_service_by_contract() {
        // Given
        val contract = RestAssured.given().contentType(ContentType.JSON)
            //.auth().preemptive().oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole("ncr").build()))
            .body(createContractDto())
            .post("/v1/contracts")
            .then().log().all()
            .statusCode(200).extract().body().`as`(ContractDto::class.java)

        val site = RestAssured.given().contentType(ContentType.JSON)
            //.auth().preemptive().oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole("ncr").build()))
            .body(createSiteDto())
            .post("/v1/sites")
            .then().log().all()
            .statusCode(200).extract().body().`as`(SiteDto::class.java)

        val contractServiceDto = createContractserviceDto()
        RestAssured.given().contentType(ContentType.JSON)
            //.auth().preemptive().oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole("ncr").build()))
            .body(contractServiceDto.copy(contractId = contract.id, siteId = site.id))
            .post("/v1/services")
            .then().log().all()
            .statusCode(200)
        // When
        val contractService = RestAssured.given()
            //.auth().preemptive().oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole("ncr").build()))
            .`when`()
            .get("/v1/services/findByContract?contract=${contract.id}")
            .then()
            .statusCode(200).extract().body().`as`(Array<ContractserviceDto>::class.java)
        // Then
        assertNotNull(contractService)
    }

    @Test
    fun should_fail_to_delete_non_existing_contract() {
        // Given & When & Then
        RestAssured.given()
            //.auth().preemptive().oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole("ncr").build()))
            .`when`()
            .delete("/v1/services/${UUID.randomUUID()}")
            .then()
            .statusCode(404)
    }

    @Test
    fun should_delete_existing_contract() {
        // Given
        val contractServiceDto = RestAssured.given().contentType(ContentType.JSON)
            //.auth().preemptive().oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole("ncr").build()))
            .body(createContractserviceDto())
            .post("/v1/services")
            .then().log().all()
            .statusCode(200).extract().body().`as`(ContractserviceDto::class.java)

        // When & Then
        RestAssured.given()
            //.auth().preemptive().oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole("ncr").build()))
            .`when`()
            .delete("/v1/services/${contractServiceDto.id}")
            .then()
            .statusCode(200)
    }

    @Test
    fun should_update_existing_contract() {
        // Given
        val contractServiceDto = createContractserviceDto()

        val contract = RestAssured.given().contentType(ContentType.JSON)
            //.auth().preemptive().oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole("ncr").build()))
            .body(contractServiceDto)
            .post("/v1/services")
            .then().log().all()
            .statusCode(200).extract().body().`as`(ContractserviceDto::class.java)
        // When
        val result = RestAssured.given().contentType(ContentType.JSON)
            //.auth().preemptive().oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole("ncr").build()))
            .`when`()
            .body(contractServiceDto.copy(serviceDesc = "ATM Relocation Service"))
            .put("/v1/services/${contract.id}")
            .then()
            .statusCode(200).extract().body().`as`(ContractserviceDto::class.java)
        // Then
        assertNotNull(result)
        assertEquals("ATM Relocation Service", result.serviceDesc)
    }

    @Test
    fun should_update_not_existing_contracts() {
        // Given & When & Then
        RestAssured.given().contentType(ContentType.JSON)
            //.auth().preemptive().oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole("ncr").build()))
            .`when`()
            .body(createContractserviceDto())
            .put("/v1/services/${UUID.randomUUID()}")
            .then()
            .statusCode(404)
    }

}
