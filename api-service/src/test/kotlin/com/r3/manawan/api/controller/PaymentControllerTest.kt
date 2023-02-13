package com.r3.manawan.api.controller

import com.r3.manawan.api.client.dto.PaymentDto
import com.r3.manawan.api.dto.ConfirmPaymentDto
import com.r3.manawan.api.dto.CreateInvestmentPaymentDto
import com.r3.manawan.api.dto.CreateInvestmentPaymentsDto
import com.r3.manawan.cordapp.states.PaymentState
import com.r3.manawan.cordapp.states.PaymentStatus
import com.tngtech.keycloakmock.api.TokenConfig
import io.restassured.RestAssured
import io.restassured.http.ContentType
import java.time.LocalDate
import java.util.UUID
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test

class PaymentControllerTest : BaseController() {

    private val testFromAccount = UUID.randomUUID()
    private val testToAccount = UUID.randomUUID()
    private val testState = PaymentState.SCHEDULED

    private fun buildConfirmation() = ConfirmPaymentDto(
        LocalDate.now(),
        Double.MAX_VALUE,
        0
    )

    private fun buildPayment(tokenId: UUID) = CreateInvestmentPaymentDto(
        PaymentStatus.INVESTMENT_PAYMENT,
        tokenId,
        testFromAccount,
        LocalDate.now(),
        Double.MAX_VALUE
    )

    @Test
    fun create_payment_schedule() {
        val tokenId = UUID.randomUUID()
        // Create Payment Schedule
        val id = RestAssured.given().contentType(ContentType.JSON)
            .auth()
            .preemptive()
            .oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole("manawan-admin").build()))
            .body(CreateInvestmentPaymentsDto(listOf(buildPayment(tokenId))))
            .post("/payments")
            .then().log().all()
            .statusCode(200).extract().body().`as`(ArrayList::class.java).first()

        assertNotNull(id)

        RestAssured.given().contentType(ContentType.JSON)
            .auth()
            .preemptive()
            .oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole("manawan-admin").build()))
            .param("tokenId", tokenId)
            .get("/payments")
            .then().log().all()
            .statusCode(200)

        RestAssured.given().contentType(ContentType.JSON)
            .auth()
            .preemptive()
            .oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole("manawan-admin").build()))
            .param("fromAccountId", testFromAccount)
            .get("/payments")
            .then().log().all()
            .statusCode(200)

        RestAssured.given().contentType(ContentType.JSON)
            .auth()
            .preemptive()
            .oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole("manawan-admin").build()))
            .param("toAccountId", testToAccount)
            .get("/payments")
            .then().log().all()
            .statusCode(200)

        RestAssured.given().contentType(ContentType.JSON)
            .auth()
            .preemptive()
            .oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole("manawan-admin").build()))
            .param("state", testState)
            .get("/payments")
            .then().log().all()
            .statusCode(200)

        RestAssured.given().contentType(ContentType.JSON)
            .auth()
            .preemptive()
            .oauth2(mock.getAccessToken(
                TokenConfig.aTokenConfig()
                    .withPreferredUsername("manawan-admin")
                    .withRealmRole("manawan-admin")
                    .build()))
            .body(buildConfirmation())
            .post("/payments/$id/confirm")
            .then().log().all()
            .statusCode(200)
    }

    @Test
    fun aifm_can_confirm_payment() {
        // Create Payment Schedule
        val tokenId = UUID.randomUUID()
        val id = RestAssured.given().contentType(ContentType.JSON)
            .auth()
            .preemptive()
            .oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole("manawan-admin").build()))
            .body(CreateInvestmentPaymentsDto(listOf(buildPayment(tokenId))))
            .post("/payments")
            .then().log().all()
            .statusCode(200).extract().body().`as`(ArrayList::class.java).first()

        assertNotNull(id)

        var payments: List<PaymentDto> = RestAssured.given().contentType(ContentType.JSON)
            .auth()
            .preemptive()
            .oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole("manawan-admin").build()))
            .param("tokenId", tokenId)
            .get("/payments")
            .then().log().all()
            .statusCode(200).extract().body().`as`(Array<PaymentDto>::class.java).asList()

        assertEquals(PaymentState.SCHEDULED, payments.filter { it.tokenId.equals(tokenId) }.first().state)

        RestAssured.given().contentType(ContentType.JSON)
            .auth()
            .preemptive()
            .oauth2(mock.getAccessToken(
                TokenConfig.aTokenConfig()
                    .withPreferredUsername("manawan-admin")
                    .withRealmRole("manawan-admin")
                    .build()))
            .body(buildConfirmation())
            .post("/payments/$id/confirm")
            .then().log().all()
            .statusCode(200)

        payments = RestAssured.given().contentType(ContentType.JSON)
            .auth()
            .preemptive()
            .oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole("manawan-admin").build()))
            .param("tokenId", tokenId)
            .get("/payments")
            .then().log().all()
            .statusCode(200).extract().body().`as`(Array<PaymentDto>::class.java).asList()

        assertEquals(PaymentState.CONFIRMED, payments.filter { it.tokenId.equals(tokenId) }.first().state)
    }
}