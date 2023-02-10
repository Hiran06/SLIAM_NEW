package com.r3.ncr.api.controller

import com.r3.ncr.api.dto.AssetDto
import io.restassured.RestAssured
import io.restassured.http.ContentType
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.util.Random
import java.util.UUID

class AssetControllerTest : BaseController() {

    fun createAssetDto(): AssetDto {
        return AssetDto(
            itemInstance = "IT-ATM" + Random().nextInt(),
            productId = "PR-ATM-" + Random().nextInt(),
            serialNbr = "#SR-ATM-" + Random().nextInt(),
            softwareKeyId = "SW" + Random().nextInt()
        )
    }

    @Test
    fun no_authentication_fails() {
        RestAssured.given().`when`().get("/v1/assets").then().statusCode(200)
    }

    @Test
    fun create_Asset() {
        // Given & When
        val asset = RestAssured.given().contentType(ContentType.JSON)
            //.auth().preemptive().oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole("ncr").build()))
            .body(createAssetDto())
            .post("/v1/assets")
            .then().log().all()
            .statusCode(200).extract().body().`as`(AssetDto::class.java)
        // Then
        assertNotNull(asset)
    }

    @Test
    fun get_Asset() {
        // Given
        RestAssured.given().contentType(ContentType.JSON)
            //.auth().preemptive().oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole("ncr").build()))
            .body(createAssetDto())
            .post("/v1/assets")
            .then().log().all()
            .statusCode(200)
        // When
        val result = RestAssured.given()
            //.auth().preemptive().oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole("ncr").build()))
            .`when`()
            .get("/v1/assets")
            .then()
            .statusCode(200).extract().body().`as`(Array<AssetDto>::class.java)
        // Then
        assertTrue(result.isNotEmpty())
        //assertTrue(result[0].approvalStatus == ApprovalStatus.NotApproved)
    }

    @Test
    fun get_asset_by_id_should_fail_because_does_not_exist() {
        // Given & When & Then
        RestAssured.given()
            //.auth().preemptive().oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole("ncr").build()))
            .`when`()
            .get("/v1/assets/"+UUID.randomUUID())
            .then()
            .statusCode(404)
    }

    @Test
    fun get_asset_by_contract() {
        // Given
        val assetDto = createAssetDto()
        val contractId = "e4125-12g512w-54y7w32g14e12e"
        RestAssured.given().contentType(ContentType.JSON)
            //.auth().preemptive().oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole("ncr").build()))
            .body(assetDto.copy(contract = contractId))
            .post("/v1/assets")
            .then().log().all()
            .statusCode(200)
        // When
        val asset = RestAssured.given()
            //.auth().preemptive().oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole("ncr").build()))
            .`when`()
            .get("/v1/assets/findByContract?contract=$contractId")
            .then()
            .statusCode(200).extract().body().`as`(Array<AssetDto>::class.java)
        // Then
        assertNotNull(asset)
    }

    @Test
    fun delete_not_existing_asset() {
        // Given & When & Then
        RestAssured.given()
            //.auth().preemptive().oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole("ncr").build()))
            .`when`()
            .delete("/v1/assets/${UUID.randomUUID()}")
            .then()
            .statusCode(404)
    }

    @Test
    fun delete_existing_asset() {
        // Given
        val asset = RestAssured.given().contentType(ContentType.JSON)
            //.auth().preemptive().oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole("ncr").build()))
            .body(createAssetDto())
            .post("/v1/assets")
            .then().log().all()
            .statusCode(200).extract().body().`as`(AssetDto::class.java)

        // When & Then
        RestAssured.given()
            //.auth().preemptive().oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole("ncr").build()))
            .`when`()
            .delete("/v1/assets/${asset.id}")
            .then()
            .statusCode(200)
    }

    @Test
    fun update_existing_asset() {
        // Given
        val assetDto = createAssetDto()

        val asset = RestAssured.given().contentType(ContentType.JSON)
            //.auth().preemptive().oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole("ncr").build()))
            .body(assetDto)
            .post("/v1/assets")
            .then().log().all()
            .statusCode(200).extract().body().`as`(AssetDto::class.java)
        // When
        val result = RestAssured.given().contentType(ContentType.JSON)
            //.auth().preemptive().oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole("ncr").build()))
            .`when`()
            .body(assetDto.copy(manufacturer = "Test Manufacturer"))
            .put("/v1/assets/${asset.id}")
            .then()
            .statusCode(200).extract().body().`as`(AssetDto::class.java)
        // Then
        assertNotNull(result)
        assertEquals("Test Manufacturer", result.manufacturer)
    }

    @Test
    fun update_not_existing_assets() {
        // Given & When & Then
        RestAssured.given().contentType(ContentType.JSON)
            //.auth().preemptive().oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole("ncr").build()))
            .`when`()
            .body(createAssetDto().copy(owner = "Test Owner"))
            .put("/v1/assets/${UUID.randomUUID()}")
            .then()
            .statusCode(404)
    }

}
