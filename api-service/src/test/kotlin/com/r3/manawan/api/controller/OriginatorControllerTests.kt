package com.r3.manawan.api.controller

import com.r3.manawan.api.dto.toModel
import com.r3.manawan.api.model.Originator
import com.r3.manawan.api.model.enum.ApprovalStatus
import com.tngtech.keycloakmock.api.TokenConfig.aTokenConfig
import io.restassured.RestAssured
import io.restassured.http.ContentType
import java.util.UUID
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class OriginatorControllerTests : BaseController() {

    @Test
    fun no_authentication_fails() {
        RestAssured.given().`when`().get("/originators").then().statusCode(401)
        RestAssured.given().`when`().get("/originators/TestOriginator").then().statusCode(401)
        RestAssured.given().`when`().get("/originators/unapproved").then().statusCode(401)
    }

    @Test
    fun create_originator() {
        // Given & When
        val id = RestAssured.given().contentType(ContentType.JSON)
            .auth()
            .preemptive()
            .oauth2(mock.getAccessToken(aTokenConfig().withRealmRole("manawan-onboarder").build()))
            .body(buildOriginatorDto())
            .post("/originators")
            .then().log().all()
            .statusCode(200).extract().body().`as`(UUID::class.java)
        // Then
        assertNotNull(id)
    }

    @Test
    fun get_originator() {
        // Given
        RestAssured.given().contentType(ContentType.JSON)
            .auth()
            .preemptive()
            .oauth2(mock.getAccessToken(aTokenConfig().withRealmRole("manawan-onboarder").build()))
            .body(buildOriginatorDto())
            .post("/originators")
            .then().log().all()
            .statusCode(200)
        // When
        val result = RestAssured.given()
            .auth()
            .preemptive()
            .oauth2(mock.getAccessToken(aTokenConfig().withRealmRole("manawan-onboarder").build()))
            .`when`()
            .get("/originators")
            .then()
            .statusCode(200).extract().body().`as`(Array<Originator>::class.java)
        // Then
        assertTrue(result.size > 0)
    }

    @Test
    fun get_originator_by_name_should_fail_because_does_not_exist() {
        // Given & When & Then
        RestAssured.given()
            .auth()
            .preemptive()
            .oauth2(mock.getAccessToken(aTokenConfig().withRealmRole("manawan-onboarder").build()))
            .`when`()
            .get("/originators/NonExistingOriginator")
            .then()
            .statusCode(404)
    }

    @Test
    fun get_originator_by_name() {
        // Given
        val originatorDto = buildOriginatorDto()
        RestAssured.given().contentType(ContentType.JSON)
            .auth()
            .preemptive()
            .oauth2(mock.getAccessToken(aTokenConfig().withRealmRole("manawan-onboarder").build()))
            .body(originatorDto)
            .post("/originators")
            .then().log().all()
            .statusCode(200)
        // When
        val originator = RestAssured.given()
            .auth()
            .preemptive()
            .oauth2(mock.getAccessToken(aTokenConfig().withRealmRole("manawan-onboarder").build()))
            .`when`()
            .get("/originators/${originatorDto.originatorName}")
            .then()
            .statusCode(200).extract().body().`as`(Originator::class.java)
        // Then
        assertNotNull(originator)
    }

    @Test
    fun delete_not_existing_originator() {
        // Given & When & Then
        RestAssured.given()
            .auth()
            .preemptive()
            .oauth2(mock.getAccessToken(aTokenConfig().withRealmRole("manawan-onboarder").build()))
            .`when`()
            .delete("/originators/${UUID.randomUUID()}")
            .then()
            .statusCode(404)
    }

    @Test
    fun delete_existing_originator() {
        // Given
        val id = RestAssured.given().contentType(ContentType.JSON)
            .auth()
            .preemptive()
            .oauth2(mock.getAccessToken(aTokenConfig().withRealmRole("manawan-onboarder").build()))
            .body(buildOriginatorDto())
            .post("/originators")
            .then().log().all()
            .statusCode(200).extract().body().`as`(UUID::class.java)

        // When & Then
        RestAssured.given()
            .auth()
            .preemptive()
            .oauth2(mock.getAccessToken(aTokenConfig().withRealmRole("manawan-onboarder").build()))
            .`when`()
            .delete("/originators/${id}")
            .then()
            .statusCode(200)
    }

    @Test
    fun update_existing_originator() {
        // Given
        val originatorDto = buildOriginatorDto()
        val id = RestAssured.given().contentType(ContentType.JSON)
            .auth()
            .preemptive()
            .oauth2(mock.getAccessToken(aTokenConfig().withRealmRole("manawan-onboarder").build()))
            .body(originatorDto)
            .post("/originators")
            .then().log().all()
            .statusCode(200).extract().body().`as`(UUID::class.java)
        // When
        val result = RestAssured.given().contentType(ContentType.JSON)
            .auth()
            .preemptive()
            .oauth2(mock.getAccessToken(aTokenConfig().withRealmRole("manawan-onboarder").build()))
            .`when`()
            .body(originatorDto.copy(originatorName = "New name").toModel("user"))
            .put("/originators/${id}")
            .then()
            .statusCode(200).extract().body().`as`(Originator::class.java)
        // Then
        assertNotNull(result)
        assertEquals("New name", result.originatorName)
    }

    @Test
    fun update_not_existing_originator() {
        // Given & When & Then
        RestAssured.given().contentType(ContentType.JSON)
            .auth()
            .preemptive()
            .oauth2(mock.getAccessToken(aTokenConfig().withRealmRole("manawan-onboarder").build()))
            .`when`()
            .body(buildOriginatorDto().toModel("user"))
            .put("/originators/${UUID.randomUUID()}")
            .then()
            .statusCode(404)
    }

    @Test
    fun list_all_unapproved_originators() {
        // Given
        RestAssured.given().contentType(ContentType.JSON)
            .auth()
            .preemptive()
            .oauth2(mock.getAccessToken(aTokenConfig().withRealmRole("manawan-onboarder").build()))
            .body(buildOriginatorDto())
            .post("/originators")
            .then().log().all()
            .statusCode(200)
        // When
        val result = RestAssured.given()
            .auth()
            .preemptive()
            .oauth2(mock.getAccessToken(aTokenConfig().withRealmRole("manawan-approver").build()))
            .`when`()
            .get("/originators/unapproved")
            .then()
            .statusCode(200).extract().body().`as`(Array<Originator>::class.java)
        // Then
        assertTrue(result.size > 0)
        result.forEach {
            assertEquals(ApprovalStatus.NotApproved, it.approvalStatus)
        }
    }
}