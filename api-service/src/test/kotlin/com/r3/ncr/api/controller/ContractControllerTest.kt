package com.r3.ncr.api.controller

import com.r3.ncr.api.config.SecurityRole
import com.r3.ncr.api.dto.ContractDto
import com.r3.ncr.api.dto.CustomerDto
import com.r3.ncr.api.dto.ImportExecutionResponse
import com.r3.ncr.api.model.enum.ContractCategory
import com.tngtech.keycloakmock.api.TokenConfig
import io.restassured.RestAssured
import io.restassured.http.ContentType
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.io.File
import java.util.UUID

class ContractControllerTest : BaseController() {

    @Test
    fun should_no_authentication_fails() {
        RestAssured.given().`when`().get("/contracts").then().statusCode(401)
    }

    /*@Test
    fun should_get_contract() {
        // Given
        RestAssured.given()
            .auth().preemptive().oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole(SecurityRole.NCR_ADMIN.roleName).build()))
            .multiPart("file", File ("src/test/resources/import/customer-sample.csv")).`when`()
            .post("/impex/import/customers")
            .then().log().all()
            .assertThat()
            .statusCode(200)
            .and().extract().body().`as`(ImportExecutionResponse::class.java)

        RestAssured.given()
            .auth().preemptive().oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole(SecurityRole.NCR_ADMIN.roleName).build()))
            .multiPart("file", File ("src/test/resources/import/site-sample.csv")).`when`()
            .post("/impex/import/sites")
            .then().log().all()
            .assertThat()
            .statusCode(200)
            .and().extract().body().`as`(ImportExecutionResponse::class.java)

        val importFile = File ("src/test/resources/import/contract-sample.csv")
        importFile.exists()
        RestAssured.given()
            .auth().preemptive().oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole(SecurityRole.NCR_ADMIN.roleName).build()))
            .multiPart("file", importFile).`when`()
            .post("/impex/import/contracts")
            .then().log().all()
            .assertThat()
            .statusCode(200)
            .and().extract().body().`as`(ImportExecutionResponse::class.java)

        // When
        val result = RestAssured.given()
            .auth().preemptive().oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole(SecurityRole.NCR_ADMIN.roleName).build()))
            .`when`()
            .get("/contracts")
            .then()
            .statusCode(200).extract().body().`as`(Array<ContractDto>::class.java)
        // Then
        assertTrue(result.isNotEmpty())
    }*/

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

}
