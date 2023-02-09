package com.r3.manawan.api.controller

import com.r3.manawan.api.client.dto.ManawanTokenDto
import com.r3.manawan.api.client.dto.TokenRatingDto
import com.r3.manawan.api.dto.InvestorDto
import com.r3.manawan.api.model.Investor
import com.r3.manawan.cordapp.states.AssetType
import com.tngtech.keycloakmock.api.TokenConfig
import io.restassured.RestAssured
import io.restassured.http.ContentType
import java.time.LocalDate
import java.util.Random
import java.util.UUID
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test
import org.springframework.test.annotation.DirtiesContext

class ManawanTokenControllerTests : BaseController() {

    fun createInvestorDto() : InvestorDto {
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

    fun createManawanTokenDto(investorName: String) : ManawanTokenDto {
        return ManawanTokenDto(
            id = null,
            investorName = investorName,
            startDate = LocalDate.now(),
            crefoLowerBound = 100,
            crefoUpperBound = 1000,
            companyMaxConcentrationPercent = 50,
            industryMaxConcentrationPercent = 100,
            plannedNominal = 100,
            rampUpPeriod = 100,
            nominalCouponPercent = 50.0,
            couponPaymentFrequencyMonths = 12,
            rating = TokenRatingDto("AA", "BB"),
            createdBy = "Mr Manawan",
            createdDate = LocalDate.now(),
            assetType = AssetType.LEASING_BIKES.toString(),
            tokenName = "Manawan Token #1",
            assetResidualValuePercent = 10,
            originatorNames = listOf("Hofmann Leasing"),
            discountPercent = 6.00,
            maxLeasingPeriod = 36,
            couponPaymentOffset = 1,
            upfrontFeePercent = 0.20,
            runningFeePercent = 0.02,
            cashPayoutPercent = 100.0,
            maxAverageCrefoScore = 250

        )
    }

    private val testEditRating = TokenRatingDto(
        creditRating = "abc",
        esgRating = "dfg"
    )

    @Test
    fun no_authentication_fails() {
        RestAssured.given().`when`().get("/manawanTokens").then().statusCode(401)
    }

    @Test
    fun create_manawanToken_proposal() {
        // Given
        val investorDto = createInvestorDto()
        RestAssured.given().contentType(ContentType.JSON)
            .auth()
            .preemptive()
            .oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole("manawan-onboarder").build()))
            .body(investorDto)
            .post("/investors")
            .then().log().all()
            .statusCode(200).extract().body().`as`(Investor::class.java)
        // When & Then
        RestAssured.given().contentType(ContentType.JSON)
            .auth()
            .preemptive()
            .oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole("manawan-token-manager").build()))
            .body(createManawanTokenDto(investorDto.investorName))
            .post("/manawanTokens")
            .then().log().all()
            .statusCode(200)
    }

    @Test
    fun get_manawanToken() {
        // Given
        val investorDto = createInvestorDto()
        RestAssured.given().contentType(ContentType.JSON)
            .auth()
            .preemptive()
            .oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole("manawan-onboarder").build()))
            .body(investorDto)
            .post("/investors")
            .then().log().all()
            .statusCode(200).extract().body().`as`(Investor::class.java)
        RestAssured.given().contentType(ContentType.JSON)
            .auth()
            .preemptive()
            .oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole("manawan-token-manager").build()))
            .body(createManawanTokenDto(investorDto.investorName))
            .post("/manawanTokens")
            .then().log().all()
            .statusCode(200)
        // When
        val result = RestAssured.given()
            .auth()
            .preemptive()
            .oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole("manawan-token-manager").build()))
            .`when`()
            .get("/manawanTokens")
            .then()
            .statusCode(200).extract().body().`as`(Array<ManawanTokenDto>::class.java)
        // Then
        assertTrue(result.size > 0)
    }

    @Test
    @DirtiesContext(methodMode = DirtiesContext.MethodMode.BEFORE_METHOD)
    fun get_on_an_empty_list_should_return_200_with_empty_response() {
        val response = RestAssured.given()
            .auth()
            .preemptive()
            .oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole("manawan-token-manager").build()))
            .`when`()
            .get("/manawanTokens")
            .then()
            .statusCode(200).extract().body().`as`(List::class.java)
        assertTrue(response.size == 0)
    }

    @Test
    fun list_manawanTokens_by_id() {
        // Given
        val investorDto = createInvestorDto()
        RestAssured.given().contentType(ContentType.JSON)
            .auth()
            .preemptive()
            .oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole("manawan-onboarder").build()))
            .body(investorDto)
            .post("/investors")
            .then().log().all()
            .statusCode(200).extract().body().`as`(Investor::class.java)
        val id = RestAssured.given().contentType(ContentType.JSON)
            .auth()
            .preemptive()
            .oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole("manawan-token-manager").build()))
            .body(createManawanTokenDto(investorDto.investorName))
            .post("/manawanTokens")
            .then().log().all()
            .statusCode(200).extract().body().`as`(UUID::class.java)
        // When
        val result = RestAssured.given()
            .auth()
            .preemptive()
            .oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole("manawan-token-manager").build()))
            .`when`()
            .get("/manawanTokens/${id}")
            .then()
            .statusCode(200).extract().body().`as`(ManawanTokenDto::class.java)
        // Then
        assertEquals(investorDto.investorName, result.investorName)
    }

    @Test
    fun search_for_non_existent_token() {
        // Given & When & Then
        RestAssured.given()
            .auth()
            .preemptive()
            .oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole("manawan-token-manager").build()))
            .`when`()
            .get("/manawanTokens/Something")
            .then()
            .statusCode(404)
    }

    @Test
    fun approve_ManawanToken() {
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
        RestAssured.given()
            .auth()
            .preemptive()
            .oauth2(mock.getAccessToken(
                TokenConfig.aTokenConfig().
                withSubject("approver").
                withRealmRole("manawan-approver").build()))
            .`when`()
            .post("/investors/${investor.id}/approve")
            .then()
            .statusCode(200)
        val id = RestAssured.given().contentType(ContentType.JSON)
            .auth()
            .preemptive()
            .oauth2(
                mock.getAccessToken(
                    TokenConfig.aTokenConfig().withRealmRole("manawan-token-manager").withSubject("Not Plamena")
                        .build()
                )
            )
            .body(createManawanTokenDto(investorDto.investorName))
            .post("/manawanTokens")
            .then().log().all()
            .statusCode(200).extract().body().`as`(UUID::class.java)
        // When & Then
        RestAssured.given()
            .auth()
            .preemptive()
            .oauth2(
                mock.getAccessToken(
                    TokenConfig.aTokenConfig().withRealmRole("manawan-approver").withSubject("Plamena").build()
                )
            )
            .`when`()
            .put("/manawanTokens/${id}/approve")
            .then()
            .statusCode(200)
    }

    @Test
    fun approve_not_existing_ManawanToken() {
        // Given & When & Then
        RestAssured.given()
            .auth()
            .preemptive()
            .oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole("manawan-approver").build()))
            .`when`()
            .put("/manawanTokens/Something/approve")
            .then()
            .statusCode(404)
    }

    @Test
    fun edit_token_rating() {
        // Given
        val investorDto = createInvestorDto()
        RestAssured.given().contentType(ContentType.JSON)
            .auth()
            .preemptive()
            .oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole("manawan-onboarder").build()))
            .body(investorDto)
            .post("/investors")
            .then().log().all()
            .statusCode(200).extract().body().`as`(Investor::class.java)
        val id = RestAssured.given().contentType(ContentType.JSON)
            .auth()
            .preemptive()
            .oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole("manawan-token-manager").build()))
            .body(createManawanTokenDto(investorDto.investorName))
            .post("/manawanTokens")
            .then().log().all()
            .statusCode(200).extract().body().`as`(UUID::class.java)
        // When & Then
        RestAssured.given().contentType(ContentType.JSON)
            .auth()
            .preemptive()
            .oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole("manawan-token-manager").build()))
            .`when`()
            .body(testEditRating)
            .put("/manawanTokens/${id}/edit-rating")
            .then()
            .statusCode(200)
    }

    @Test
    fun edit_token_rating_with_same_values() {
        // Given
        val investorDto = createInvestorDto()
        RestAssured.given().contentType(ContentType.JSON)
            .auth()
            .preemptive()
            .oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole("manawan-onboarder").build()))
            .body(investorDto)
            .post("/investors")
            .then().log().all()
            .statusCode(200).extract().body().`as`(Investor::class.java)
        val id = RestAssured.given().contentType(ContentType.JSON)
            .auth()
            .preemptive()
            .oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole("manawan-token-manager").build()))
            .body(createManawanTokenDto(investorDto.investorName))
            .post("/manawanTokens")
            .then().log().all()
            .statusCode(200).extract().body().`as`(UUID::class.java)
        RestAssured.given().contentType(ContentType.JSON)
            .auth()
            .preemptive()
            .oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole("manawan-token-manager").build()))
            .`when`()
            .body(testEditRating)
            .put("/manawanTokens/${id}/edit-rating")
            .then()
            .statusCode(200)
        // When & Then
        RestAssured.given().contentType(ContentType.JSON)
            .auth()
            .preemptive()
            .oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole("manawan-token-manager").build()))
            .`when`()
            .body(testEditRating)
            .put("/manawanTokens/${id}/edit-rating")
            .then()
            .statusCode(400)
    }

    @Test
    fun edit_rating_for_not_existing_token() {
        // Given & When & Then
        RestAssured.given().contentType(ContentType.JSON)
            .auth()
            .preemptive()
            .oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole("manawan-token-manager").build()))
            .`when`()
            .body(testEditRating)
            .put("/manawanTokens/Something/edit-rating")
            .then()
            .statusCode(404)
    }
}