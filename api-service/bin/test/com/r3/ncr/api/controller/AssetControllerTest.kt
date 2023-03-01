package com.r3.ncr.api.controller

import com.r3.ncr.api.dto.AssetDto
import com.r3.ncr.api.dto.ContractDto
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

class AssetControllerTest : BaseController() {

    @Test
    fun should_no_authentication_fails() {
        RestAssured.given().`when`().get("/assets").then().statusCode(200)
    }

    @Test
    fun should_create_Asset() {
        // Given & When
        val asset = RestAssured.given().contentType(ContentType.JSON)
            .auth().preemptive().oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole("ncr").build()))
            .body(createAssetDto())
            .post("/assets")
            .then().log().all()
            .statusCode(200).extract().body().`as`(AssetDto::class.java)
        // Then
        assertNotNull(asset)
    }

    @Test
    fun should_get_asset() {
        // Given
        RestAssured.given().contentType(ContentType.JSON)
            .auth().preemptive().oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole("ncr").build()))
            .body(createAssetDto())
            .post("/assets")
            .then().log().all()
            .statusCode(200)
        // When
        val result = RestAssured.given()
            .auth().preemptive().oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole("ncr").build()))
            .`when`()
            .get("/assets")
            .then()
            .statusCode(200).extract().body().`as`(Array<AssetDto>::class.java)
        // Then
        assertTrue(result.isNotEmpty())
        //assertTrue(result[0].approvalStatus == ApprovalStatus.NotApproved)
    }

    @Test
    fun should_get_asset_by_id_should_fail_because_does_not_exist() {
        // Given & When & Then
        RestAssured.given()
            .auth().preemptive().oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole("ncr").build()))
            .`when`()
            .get("/assets/"+UUID.randomUUID())
            .then()
            .statusCode(404)
    }

    @Test
    fun should_get_asset_by_contract() {
        // Given
        val customer = createTestCustomer()

        val contract = RestAssured.given().contentType(ContentType.JSON)
            .auth().preemptive().oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole("ncr").build()))
            .body(createContractDto(customer.id!!))
            .post("/contracts")
            .then().log().all()
            .statusCode(200).extract().body().`as`(ContractDto::class.java)

        val assetDto = createAssetDto()
        RestAssured.given().contentType(ContentType.JSON)
            .auth().preemptive().oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole("ncr").build()))
            .body(assetDto.copy(contract = ContractDto(contract.id!!)))
            .post("/assets")
            .then().log().all()
            .statusCode(200)
        // When
        val asset = RestAssured.given()
            .auth().preemptive().oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole("ncr").build()))
            .`when`()
            .get("/assets/findByContract?contract=${contract.id}")
            .then()
            .statusCode(200).extract().body().`as`(Array<AssetDto>::class.java)
        // Then
        assertNotNull(asset)
    }

    @Test
    fun should_delete_not_existing_asset() {
        // Given & When & Then
        RestAssured.given()
            //.auth().preemptive().oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole("ncr").build()))
            .`when`()
            .delete("/assets/${UUID.randomUUID()}")
            .then()
            .statusCode(404)
    }

    @Test
    fun should_delete_existing_asset() {
        // Given
        val asset = RestAssured.given().contentType(ContentType.JSON)
            //.auth().preemptive().oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole("ncr").build()))
            .body(createAssetDto())
            .post("/assets")
            .then().log().all()
            .statusCode(200).extract().body().`as`(AssetDto::class.java)

        // When & Then
        RestAssured.given()
            //.auth().preemptive().oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole("ncr").build()))
            .`when`()
            .delete("/assets/${asset.id}")
            .then()
            .statusCode(200)
    }

    @Test
    fun should_update_existing_asset() {
        // Given
        val assetDto = createAssetDto()

        val asset = RestAssured.given().contentType(ContentType.JSON)
            //.auth().preemptive().oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole("ncr").build()))
            .body(assetDto)
            .post("/assets")
            .then().log().all()
            .statusCode(200).extract().body().`as`(AssetDto::class.java)
        // When
        val result = RestAssured.given().contentType(ContentType.JSON)
            //.auth().preemptive().oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole("ncr").build()))
            .`when`()
            .body(assetDto.copy(manufacturer = "Test Manufacturer"))
            .put("/assets/${asset.id}")
            .then()
            .statusCode(200).extract().body().`as`(AssetDto::class.java)
        // Then
        assertNotNull(result)
        assertEquals("Test Manufacturer", result.manufacturer)
    }

    @Test
    fun should_update_not_existing_assets() {
        // Given & When & Then
        RestAssured.given().contentType(ContentType.JSON)
            //.auth().preemptive().oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole("ncr").build()))
            .`when`()
            .body(createAssetDto().copy(owner = "Test Owner"))
            .put("/assets/${UUID.randomUUID()}")
            .then()
            .statusCode(404)
    }

}
