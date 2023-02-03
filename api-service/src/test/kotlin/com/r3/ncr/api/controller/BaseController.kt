package com.r3.ncr.api.controller

//import com.r3.ncr.api.dto.OriginatorDto
import com.r3.ncr.api.service.KeycloakManagementService
import com.tngtech.keycloakmock.api.KeycloakMock
import com.tngtech.keycloakmock.api.ServerConfig
import io.restassured.RestAssured
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.extension.ExtendWith
import org.mockito.Mockito.mock
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.test.context.TestConfiguration
import org.springframework.boot.web.server.LocalServerPort
import org.springframework.context.annotation.Bean
import org.springframework.test.context.ContextConfiguration
import org.springframework.test.context.junit.jupiter.SpringExtension

@ExtendWith(SpringExtension::class)
@SpringBootTest(
    classes = [com.r3.ncr.api.NcrAppApplication::class],
    webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
//@DirtiesContext(classMode = DirtiesContext.ClassMode.BEFORE_EACH_TEST_METHOD)
@ContextConfiguration(classes = [TestKeycloakConfiguration::class])
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.ANY)
abstract class BaseController {
    lateinit var mock: KeycloakMock

    @LocalServerPort
    val port = 0

    //lateinit var originatorDto: OriginatorDto

    @BeforeEach
    fun setup() {
        RestAssured.enableLoggingOfRequestAndResponseIfValidationFails()
        RestAssured.port = port
        mock = KeycloakMock(ServerConfig.aServerConfig().build())
        mock.start()

        /*originatorDto = buildOriginatorDto()
        createOriginator(originatorDto)*/
    }

    @AfterEach
    fun clean() {
        mock.stop()
    }

    /*fun buildOriginatorDto(): OriginatorDto {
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
            .oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole("ncr-onboarder").build()))
            .body(originatorDto)
            .post("/originators")
            .then().log().all()
            .statusCode(200).extract().body().`as`(UUID::class.java)
        // Then
        Assertions.assertNotNull(id)
    }*/
}

@TestConfiguration
open class TestKeycloakConfiguration {
    @Bean
    open fun keycloakManagementService() : KeycloakManagementService = mock(KeycloakManagementService::class.java)
}