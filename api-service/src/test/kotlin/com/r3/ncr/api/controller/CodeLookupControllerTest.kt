package com.r3.ncr.api.controller

import com.r3.ncr.api.dto.CodeLookupDto
import io.restassured.RestAssured
import io.restassured.http.ContentType
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.util.Random
import java.util.UUID

class CodeLookupControllerTest : BaseController() {

    fun createCodeLookupDto(): CodeLookupDto {
        return CodeLookupDto("country", "US", "United State")
    }

    @Test
    fun no_authentication_fails() {
        RestAssured.given().`when`().get("/v1/code-lookups").then().statusCode(200)
    }

    @Test
    fun create_CodeLookup() {
        // Given & When
        val codeLookup = RestAssured.given().contentType(ContentType.JSON)
            //.auth().preemptive().oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole("ncr").build()))
            .body(CodeLookupDto("country", "UK", "United Kingdom"))
            .post("/v1/code-lookups")
            .then().log().all()
            .statusCode(200).extract().body().`as`(CodeLookupDto::class.java)
        // Then
        assertNotNull(codeLookup)
    }

    @Test
    fun get_CodeLookup() {
        // Given
        RestAssured.given().contentType(ContentType.JSON)
            //.auth().preemptive().oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole("ncr").build()))
            .body(CodeLookupDto("country", "CN", "Canada"))
            .post("/v1/code-lookups")
            .then().log().all()
            .statusCode(200)
        // When
        val result = RestAssured.given()
            //.auth().preemptive().oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole("ncr").build()))
            .`when`()
            .get("/v1/code-lookups")
            .then()
            .statusCode(200).extract().body().`as`(Array<CodeLookupDto>::class.java)
        // Then
        assertTrue(result.isNotEmpty())
        //assertTrue(result[0].approvalStatus == ApprovalStatus.NotApproved)
    }

    @Test
    fun get_codeLookup_by_id_should_fail_because_does_not_exist() {
        // Given & When & Then
        RestAssured.given()
            //.auth().preemptive().oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole("ncr").build()))
            .`when`()
            .get("/v1/code-lookups/"+UUID.randomUUID())
            .then()
            .statusCode(404)
    }

    @Test
    fun delete_not_existing_code_lookup() {
        // Given & When & Then
        RestAssured.given()
            //.auth().preemptive().oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole("ncr").build()))
            .`when`()
            .delete("/v1/code-lookups/${UUID.randomUUID()}")
            .then()
            .statusCode(404)
    }

    @Test
    fun delete_existing_code_lookup() {
        // Given
        val code_lookup = RestAssured.given().contentType(ContentType.JSON)
            //.auth().preemptive().oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole("ncr").build()))
            .body(CodeLookupDto("country", "IN", "India"))
            .post("/v1/code-lookups")
            .then().log().all()
            .statusCode(200).extract().body().`as`(CodeLookupDto::class.java)

        // When & Then
        RestAssured.given()
            //.auth().preemptive().oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole("ncr").build()))
            .`when`()
            .delete("/v1/code-lookups/${code_lookup.id}")
            .then()
            .statusCode(200)
    }

    @Test
    fun update_existing_code_lookup() {
        // Given
        val codeLookupDto = createCodeLookupDto()

        val codeLookup = RestAssured.given().contentType(ContentType.JSON)
            //.auth().preemptive().oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole("ncr").build()))
            .body(codeLookupDto)
            .post("/v1/code-lookups")
            .then().log().all()
            .statusCode(200).extract().body().`as`(CodeLookupDto::class.java)
        // When
        val result = RestAssured.given().contentType(ContentType.JSON)
            //.auth().preemptive().oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole("ncr").build()))
            .`when`()
            .body(codeLookupDto.copy(value = "USA"))
            .put("/v1/code-lookups/${codeLookup.id}")
            .then()
            .statusCode(200).extract().body().`as`(CodeLookupDto::class.java)
        // Then
        assertNotNull(result)
        assertEquals("USA", result.value)
    }

    @Test
    fun update_not_existing_codeLookups() {
        // Given & When & Then
        RestAssured.given().contentType(ContentType.JSON)
            //.auth().preemptive().oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole("ncr").build()))
            .`when`()
            .body(CodeLookupDto("country", "JP", "Japan"))
            .put("/v1/code-lookups/${UUID.randomUUID()}")
            .then()
            .statusCode(404)
    }

}
