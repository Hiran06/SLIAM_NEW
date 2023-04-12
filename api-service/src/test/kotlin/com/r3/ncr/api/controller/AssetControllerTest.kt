package com.r3.ncr.api.controller

import com.r3.ncr.api.config.SecurityRole
import com.r3.ncr.api.dto.AssetDto
import com.r3.ncr.api.dto.ContractDto
import com.r3.ncr.api.dto.CustomerDto
import com.tngtech.keycloakmock.api.TokenConfig
import io.restassured.RestAssured
import io.restassured.http.ContentType
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.util.UUID

class AssetControllerTest : BaseController() {

    @Test
    fun should_no_authentication_fails() {
        RestAssured.given().`when`().get("/assets").then().statusCode(200)
    }

    @Test
    fun should_create_Asset() {
        // Given
        val customer = createTestCustomer()
        val site = createTestSite(customer.id!!)

        // When
        val asset = RestAssured.given().contentType(ContentType.JSON)
            .auth().preemptive().oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole(SecurityRole.NCR_ADMIN.roleName).build()))
            .body(sampleAssetDto(customer.id!!, site.id!!, null))
            .post("/assets")
            .then().log().all()
            .statusCode(200).extract().body().`as`(AssetDto::class.java)
        // Then
        assertNotNull(asset)
    }

    @Test
    fun should_get_asset() {
        // Given
        val customer = RestAssured.given().contentType(ContentType.JSON)
            .auth().preemptive().oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole(SecurityRole.NCR_ADMIN.roleName).build()))
            .body(sampleCustomerDto())
            .post("/customers")
            .then().log().all()
            .statusCode(200).extract().body().`as`(CustomerDto::class.java)

        val site = createTestSite(customer.id!!)

        RestAssured.given().contentType(ContentType.JSON)
            .auth().preemptive().oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole(SecurityRole.NCR_ADMIN.roleName).build()))
            .body(sampleAssetDto(customer.id!!,site.id!!, null))
            .post("/assets")
            .then().log().all()
            .statusCode(200)
        // When
        val result = RestAssured.given()
            .auth().preemptive().oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole(SecurityRole.NCR_ADMIN.roleName).build()))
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
            .auth().preemptive().oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole(SecurityRole.NCR_ADMIN.roleName).build()))
            .`when`()
            .get("/assets/"+UUID.randomUUID())
            .then()
            .statusCode(404)
    }

    @Test
    fun should_get_asset_by_contract() {
        // Given
        val customer = createTestCustomer()
        val site = createTestSite(customer.id!!)

        val assetDto = RestAssured.given().contentType(ContentType.JSON)
            .auth().preemptive().oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole(SecurityRole.NCR_ADMIN.roleName).build()))
            .body(sampleAssetDto(customer.id!!,site.id!!, null))
            .post("/assets")
            .then().log().all()
            .statusCode(200).extract().body().`as`(AssetDto::class.java)

        val contract = RestAssured.given().contentType(ContentType.JSON)
            .auth().preemptive().oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole(SecurityRole.NCR_ADMIN.roleName).build()))
            .body(sampleContractDto(customer.id!!, listOf(assetDto)))
            .post("/contracts")
            .then().log().all()
            .statusCode(200).extract().body().`as`(ContractDto::class.java)

        // When
        val assetList = RestAssured.given()
            .auth().preemptive().oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole(SecurityRole.NCR_ADMIN.roleName).build()))
            .`when`()
            .get("/assets?contractId=${contract.id}")
            .then()
            .statusCode(200).extract().body().`as`(Array<AssetDto>::class.java)
        // Then
        assertNotNull(assetList)
    }

    @Test
    fun should_delete_not_existing_asset() {
        // Given & When & Then
        RestAssured.given()
            .auth().preemptive().oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole(SecurityRole.NCR_ADMIN.roleName).build()))
            .`when`()
            .delete("/assets/${UUID.randomUUID()}")
            .then()
            .statusCode(404)
    }

    @Test
    fun should_delete_existing_asset() {
        // Given
        val customer = createTestCustomer()
        val site = createTestSite(customer.id!!)

        val asset = RestAssured.given().contentType(ContentType.JSON)
            .auth().preemptive().oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole(SecurityRole.NCR_ADMIN.roleName).build()))
            .body(sampleAssetDto(customer.id!!,site.id!!, null))
            .post("/assets")
            .then().log().all()
            .statusCode(200).extract().body().`as`(AssetDto::class.java)

        // When & Then
        RestAssured.given()
            .auth().preemptive().oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole(SecurityRole.NCR_ADMIN.roleName).build()))
            .`when`()
            .delete("/assets/${asset.id}")
            .then()
            .statusCode(200)
    }

    @Test
    fun should_accept_open_proposal_to_asset() {
        // Given
        val customer = createTestCustomer()
        val site = createTestSite(customer.id!!)
        val assetDto = sampleAssetDto(customer.id!!,site.id!!, null)

        val asset = RestAssured.given().contentType(ContentType.JSON)
            .auth().preemptive().oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole(SecurityRole.NCR_ADMIN.roleName).build()))
            .body(assetDto)
            .post("/assets")
            .then().log().all()
            .statusCode(200).extract().body().`as`(AssetDto::class.java)

        // When
        val proposalAcceptResponse = RestAssured.given().contentType(ContentType.JSON)
            .auth().preemptive().oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole(SecurityRole.NCR_ADMIN.roleName).build()))
            .patch("/assets/${asset.id}/proposal/${asset.proposalId}/accept")
            .then().log().all()
            .statusCode(200)
        // Then
        assertNotNull(proposalAcceptResponse)
    }

    @Test
    fun should_propose_update_to_existing_asset() {
        // Given
        val customer = createTestCustomer()
        val site = createTestSite(customer.id!!)
        val assetDto = sampleAssetDto(customer.id!!,site.id!!, null)

        val asset = RestAssured.given().contentType(ContentType.JSON)
            .auth().preemptive().oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole(SecurityRole.NCR_ADMIN.roleName).build()))
            .body(assetDto)
            .post("/assets")
            .then().log().all()
            .statusCode(200).extract().body().`as`(AssetDto::class.java)

        // When
        val proposalAcceptResponse = RestAssured.given().contentType(ContentType.JSON)
            .auth().preemptive().oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole(SecurityRole.NCR_ADMIN.roleName).build()))
            .patch("/assets/${asset.id}/proposal/${asset.proposalId}/accept")
            .then().log().all()
            .statusCode(200)

        val result = RestAssured.given().contentType(ContentType.JSON)
            .auth().preemptive().oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole(SecurityRole.NCR_ADMIN.roleName).build()))
            .`when`()
            .body(assetDto.copy(manufacturer = "Test Manufacturer"))
            .put("/assets/${asset.id}")
            .then()
            .statusCode(200)
        // Then
        assertNotNull(proposalAcceptResponse)
        assertNotNull(result)
    }

    @Test
    fun should_update_not_existing_assets() {
        // Given
        val customer = createTestCustomer()
        val site = createTestSite(customer.id!!)

        // When & Then
        RestAssured.given().contentType(ContentType.JSON)
            .auth().preemptive().oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole(SecurityRole.NCR_ADMIN.roleName).build()))
            .`when`()
            .body(sampleAssetDto(customer.id!!, site.id!!, null).copy(manufacturer = "Test Manufacturer2"))
            .put("/assets/${UUID.randomUUID()}")
            .then()
            .statusCode(404)
    }

}
