package com.r3.manawan.api.controller

import com.r3.manawan.api.ApiApplication
import com.r3.manawan.api.dto.OriginatorDto
import com.r3.manawan.api.service.KeycloakManagementService
import com.r3.manawan.api.service.KeycloakManagementServiceImpl
import com.tngtech.keycloakmock.api.KeycloakMock
import com.tngtech.keycloakmock.api.ServerConfig
import com.tngtech.keycloakmock.api.TokenConfig
import io.restassured.RestAssured
import io.restassured.http.ContentType
import java.util.Random
import java.util.UUID
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.extension.ExtendWith
import org.mockito.Mockito.mock
import org.mockito.kotlin.mock
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.test.context.TestConfiguration
import org.springframework.boot.web.server.LocalServerPort
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Import
import org.springframework.test.annotation.DirtiesContext
import org.springframework.test.context.ContextConfiguration
import org.springframework.test.context.junit.jupiter.SpringExtension

@ExtendWith(SpringExtension::class)
@SpringBootTest(
    classes = [ApiApplication::class],
    webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
//@DirtiesContext(classMode = DirtiesContext.ClassMode.BEFORE_EACH_TEST_METHOD)
@ContextConfiguration(classes = [TestKeycloakConfiguration::class])
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.ANY)
abstract class BaseController {
    lateinit var mock: KeycloakMock

    @LocalServerPort
    val port = 0

    lateinit var originatorDto: OriginatorDto

    @BeforeEach
    fun setup() {
        RestAssured.enableLoggingOfRequestAndResponseIfValidationFails()
        RestAssured.port = port
        mock = KeycloakMock(ServerConfig.aServerConfig().build())
        mock.start()

        originatorDto = buildOriginatorDto()
        createOriginator(originatorDto)
    }

    @AfterEach
    fun clean() {
        mock.stop()
    }

    fun buildOriginatorDto(): OriginatorDto {
        return OriginatorDto(
            originatorName = "TestOriginator-" + Random().nextInt(),
            legalEntity = "LegalEntity",
            country = "Country",
            tradeRegisterNumber = "TradeRegisterNUmber",
            licenceType = "LicenceType",
            regulator = "Regulator",
            address = "Address",
            legalRepresentative = "LegalRepresentative",
            businessActivityType = "BusinessActivityType",
            incorporationDate = "IncorporationDate",
            primaryEmail = "PrimaryEmail",
            primaryPhone = "PrimaryPhone",
            state = null
        )
    }

    fun createOriginator(originatorDto: OriginatorDto) {
        // Given & When
        val id = RestAssured.given().contentType(ContentType.JSON)
            .auth()
            .preemptive()
            .oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole("manawan-onboarder").build()))
            .body(originatorDto)
            .post("/originators")
            .then().log().all()
            .statusCode(200).extract().body().`as`(UUID::class.java)
        // Then
        Assertions.assertNotNull(id)
    }
}

@TestConfiguration
open class TestKeycloakConfiguration {
    @Bean
    open fun keycloakManagementService() : KeycloakManagementService = mock(KeycloakManagementService::class.java)
}