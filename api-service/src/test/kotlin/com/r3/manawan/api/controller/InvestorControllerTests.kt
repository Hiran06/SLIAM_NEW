package com.r3.manawan.api.controller

import com.r3.manawan.api.dto.InvestorDto
import com.r3.manawan.api.dto.toModel
import com.r3.manawan.api.model.Investor
import com.r3.manawan.api.model.enum.ApprovalStatus
import com.tngtech.keycloakmock.api.TokenConfig
import io.restassured.RestAssured
import io.restassured.http.ContentType
import java.util.Random
import java.util.UUID
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class InvestorControllerTests : BaseController() {

    fun createInvestorDto(): InvestorDto {
        return InvestorDto(
            investorName = "TestInvestor-" + Random().nextInt(),
            investorType = "TestType",
            country = "Country",
            investorLEI = "LEI",
            calculatedRiskLevel = "RiskLevel",
            investorAddress = "Address",
            primaryContactName = "Name",
            investorPrimaryPhone = "Phone",
            investorPrimaryEmail = "Email",
            state = null
        )
    }

    @Test
    fun no_authentication_fails() {
        RestAssured.given().`when`().get("/investors").then().statusCode(401)
        RestAssured.given().`when`().get("/investors/TestInvestor").then().statusCode(401)
        RestAssured.given().`when`().get("/investors/unapproved").then().statusCode(401)
    }

    @Test
    fun create_investor() {
        // Given & When
        val id = RestAssured.given().contentType(ContentType.JSON)
            .auth()
            .preemptive()
            .oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole("manawan-onboarder").build()))
            .body(createInvestorDto())
            .post("/investors")
            .then().log().all()
            .statusCode(200).extract().body().`as`(Investor::class.java)
        // Then
        assertNotNull(id)
    }

    @Test
    fun get_investor() {
        // Given
        RestAssured.given().contentType(ContentType.JSON)
            .auth()
            .preemptive()
            .oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole("manawan-onboarder").build()))
            .body(createInvestorDto())
            .post("/investors")
            .then().log().all()
            .statusCode(200)
        // When
        val result = RestAssured.given()
            .auth()
            .preemptive()
            .oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole("manawan-onboarder").build()))
            .`when`()
            .get("/investors")
            .then()
            .statusCode(200).extract().body().`as`(Array<Investor>::class.java)
        // Then
        assertTrue(result.size > 0)
        assertTrue(result[0].approvalStatus == ApprovalStatus.NotApproved)
    }

    @Test
    fun approve_investor() {
        // Given
        RestAssured.given().contentType(ContentType.JSON)
            .auth()
            .preemptive()
            .oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole("manawan-onboarder").build()))
            .body(createInvestorDto())
            .post("/investors")
            .then().log().all()
            .statusCode(200)
        var investors = RestAssured.given()
            .auth()
            .preemptive()
            .oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole("manawan-onboarder").build()))
            .`when`()
            .get("/investors")
            .then()
            .statusCode(200).extract().body().`as`(Array<Investor>::class.java)
        assertTrue(investors.size > 0)
        assertTrue(investors[0].approvalStatus == ApprovalStatus.NotApproved)

        RestAssured.given()
            .auth()
            .preemptive()
            .oauth2(mock.getAccessToken(
                TokenConfig.aTokenConfig().
                withSubject("approver").
                withRealmRole("manawan-approver").build()))
            .`when`()
            .post("/investors/${investors[0].id}/approve")
            .then()
            .statusCode(200)

        val investor = RestAssured.given()
            .auth()
            .preemptive()
            .oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole("manawan-onboarder").build()))
            .`when`()
            .get("/investors/${investors[0].investorName}")
            .then()
            .statusCode(200).extract().body().`as`(Investor::class.java)
        assertTrue(investor.approvalStatus == ApprovalStatus.Approved)
    }

    @Test
    fun get_investor_by_name_should_fail_because_does_not_exist() {
        // Given & When & Then
        RestAssured.given()
            .auth()
            .preemptive()
            .oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole("manawan-onboarder").build()))
            .`when`()
            .get("/investors/TestInvestors")
            .then()
            .statusCode(404)
    }

    @Test
    fun get_investor_by_name() {
        // Given
        val investorDto = createInvestorDto()
        RestAssured.given().contentType(ContentType.JSON)
            .auth()
            .preemptive()
            .oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole("manawan-onboarder").build()))
            .body(investorDto)
            .post("/investors")
            .then().log().all()
            .statusCode(200)
        // When
        val investor = RestAssured.given()
            .auth()
            .preemptive()
            .oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole("manawan-onboarder").build()))
            .`when`()
            .get("/investors/${investorDto.investorName}")
            .then()
            .statusCode(200).extract().body().`as`(Investor::class.java)
        // Then
        assertNotNull(investor)
    }

    @Test
    fun delete_not_existing_investor() {
        // Given & When & Then
        RestAssured.given()
            .auth()
            .preemptive()
            .oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole("manawan-onboarder").build()))
            .`when`()
            .delete("/investors/${UUID.randomUUID()}")
            .then()
            .statusCode(404)
    }

    @Test
    fun delete_existing_investor() {
        // Given
        val investor = RestAssured.given().contentType(ContentType.JSON)
            .auth()
            .preemptive()
            .oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole("manawan-onboarder").build()))
            .body(createInvestorDto())
            .post("/investors")
            .then().log().all()
            .statusCode(200).extract().body().`as`(Investor::class.java)

        // When & Then
        RestAssured.given()
            .auth()
            .preemptive()
            .oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole("manawan-onboarder").build()))
            .`when`()
            .delete("/investors/${investor.id}")
            .then()
            .statusCode(200)
    }

    @Test
    fun update_existing_investor() {
        // Given
        val investorDto = createInvestorDto()

        val investor = RestAssured.given().contentType(ContentType.JSON)
            .auth()
            .preemptive()
            .oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole("manawan-onboarder").build()))
            .body(investorDto)
            .post("/investors")
            .then().log().all()
            .statusCode(200).extract().body().`as`(Investor::class.java)
        // When
        val result = RestAssured.given().contentType(ContentType.JSON)
            .auth()
            .preemptive()
            .oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole("manawan-onboarder").build()))
            .`when`()
            .body(investorDto.copy(investorName = "New name").toModel("user"))
            .put("/investors/${investor.id}")
            .then()
            .statusCode(200).extract().body().`as`(Investor::class.java)
        // Then
        assertNotNull(result)
        assertEquals("New name", result.investorName)
    }

    @Test
    fun update_not_existing_investors() {
        // Given & When & Then
        RestAssured.given().contentType(ContentType.JSON)
            .auth()
            .preemptive()
            .oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole("manawan-onboarder").build()))
            .`when`()
            .body(createInvestorDto().copy(investorName = "New name").toModel("user"))
            .put("/investors/${UUID.randomUUID()}")
            .then()
            .statusCode(404)
    }

    @Test
    fun list_all_unapproved_investors() {
        // Given
        val investorDto = createInvestorDto()
        RestAssured.given().contentType(ContentType.JSON)
            .auth()
            .preemptive()
            .oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole("manawan-onboarder").build()))
            .body(investorDto)
            .post("/investors")
            .then().log().all()
            .statusCode(200)
        // When
        val result = RestAssured.given()
            .auth()
            .preemptive()
            .oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole("manawan-approver").build()))
            .`when`()
            .get("/investors/unapproved")
            .then()
            .statusCode(200).extract().body().`as`(Array<Investor>::class.java)
        // Then
        assertTrue(result.size > 0)
        result.forEach {
            assertEquals(ApprovalStatus.NotApproved, it.approvalStatus)
        }
    }
}