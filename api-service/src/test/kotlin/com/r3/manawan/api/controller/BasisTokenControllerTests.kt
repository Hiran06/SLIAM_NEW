package com.r3.manawan.api.controller

import com.r3.manawan.api.model.BasisToken
import com.r3.manawan.api.model.enum.PaymentMethod
import com.r3.manawan.api.model.enum.Status
import com.tngtech.keycloakmock.api.TokenConfig
import io.restassured.RestAssured
import io.restassured.http.ContentType
import java.math.BigDecimal
import java.time.LocalDate
import java.util.UUID
import org.junit.jupiter.api.Assertions
import org.junit.jupiter.api.Test

class BasisTokenControllerTests : BaseController() {

    private val testBasisToken = BasisToken(
        id = null,
        originatorId = UUID.randomUUID().toString(),
        businessType = "String",
        customerId = UUID.randomUUID().toString(),
        customerGivenName = null,
        name1 = null,
        name2 = null,
        name3 = null,
        streetAddress = "100 High St",
        city = "Berlin",
        postalCode = "AAA",
        country = "DE",
        taxId = "123",
        vatId = "123",
        crefoId = "123",
        crefoPd = BigDecimal.valueOf(0),
        crefoScore = 100,
        dateIndex = LocalDate.now(),
        customerIndustryCode = "Leasing",
        commercialRegister = "ABC",
        commercialRegisterNumber = "ABC",
        contractNumber = 1,
        paymentCycle = 1,
        paymentMethod = PaymentMethod.L,
        activationDate = LocalDate.now(),
        dateOrderIncome = LocalDate.now(),
        assetClass = "Bike",
        assetModel = "Cube Stereo",
        assetSerial = "12345",
        assetPurchasePrice = BigDecimal.valueOf(2000.00),
        assetPurchaseCurrency = "EUR",
        legalContractStartDate = LocalDate.now(),
        legalContractEndDate = LocalDate.now().plusYears(2),
        deliveryDate = LocalDate.now(),
        legalContractTermMoths = 24,
        legalContractType = "",
        legalContractResidualValue = BigDecimal.valueOf(100.00),
        legalContractMonthlyRate = BigDecimal.valueOf(10.0),
        legalContractMonthlyInsuranceRate = BigDecimal.valueOf(1.0),
        legalContractLeasingFactor = BigDecimal.valueOf(1.0),
        originalClaim = BigDecimal.valueOf(2000.00),
        remainingTerm = 24,
        outstandingClaim = BigDecimal.valueOf(2000.00),
        overduePayments = 0,
        contractStatus = 0,
        status = Status.NonStarted,
        ledgerId = null,
        fileStorage = null,
        manawanTokenId = null,
        paymentState = null
    )

    @Test
    fun create_basisToken() {
        // Given
        RestAssured.given().contentType(ContentType.JSON)
            .auth()
            .preemptive()
            .oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole("manawan-onboarder").build()))
            .body(testBasisToken)
            .post("/basisTokens")
            .then().log().all()
            .statusCode(200)
        // When
        val result = RestAssured.given()
            .auth()
            .preemptive()
            .oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole("manawan-token-manager").build()))
            .`when`()
            .get("/basisTokens")
            .then()
            .statusCode(200).extract().body().`as`(Array<BasisToken>::class.java)
        // Then
        Assertions.assertTrue(result.size > 0)
    }
}