package com.r3.ncr.api.controller

import com.r3.ncr.api.dto.AssetDto
import com.r3.ncr.api.dto.ContractDto
import com.r3.ncr.api.dto.CustomerDto
import com.r3.ncr.api.dto.SiteDto
import com.r3.ncr.api.model.enum.AssetStatus
import com.r3.ncr.api.model.enum.AssetType
import com.r3.ncr.api.service.KeycloakManagementService
import com.tngtech.keycloakmock.api.KeycloakMock
import com.tngtech.keycloakmock.api.ServerConfig
import com.tngtech.keycloakmock.api.TokenConfig
import io.restassured.RestAssured
import io.restassured.http.ContentType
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
import java.time.LocalDateTime
import java.util.*

@ExtendWith(SpringExtension::class)
@SpringBootTest(classes = [com.r3.ncr.api.NcrAppApplication::class], webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
//@DirtiesContext(classMode = DirtiesContext.ClassMode.BEFORE_EACH_TEST_METHOD)
@ContextConfiguration(classes = [TestKeycloakConfiguration::class])
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.ANY)
abstract class BaseController {
    lateinit var mock: KeycloakMock

    @LocalServerPort
    val port = 0

    @BeforeEach
    fun setup() {
        RestAssured.enableLoggingOfRequestAndResponseIfValidationFails()
        RestAssured.port = port
        mock = KeycloakMock(ServerConfig.aServerConfig().build())
        mock.start()

    }

    @AfterEach
    fun clean() {
        mock.stop()
    }

    fun createContractDto(customerId: String): ContractDto {
        return ContractDto(
            contractNbr = "CTR-"+ Random().nextInt(),
            customer = CustomerDto(customerId),
            ncrId = "NCR-"+ Random().nextInt()
        )
    }

    fun createCustomerDto(): CustomerDto {
        return CustomerDto(
            customerNbr = "CS-"+ Random().nextInt(),
            customerName = "Test Bank 1"
        )
    }

    fun createAssetDto(customerId: String, siteId: String): AssetDto {
        return AssetDto(
            assetType = AssetType.ATM,
            manufacturer = "NCR",
            itemInstance = "IT-ATM" + Random().nextInt(),
            productId = "PR-ATM-" + Random().nextInt(),
            serialNbr = "#SR-ATM-" + Random().nextInt(),
            softwareKeyId = "v2.1",
            owner = "NCR",
            addressLine1 = "1, Peachtree Street",
            addressLine2 = "",
            city = "Atlanta",
            state = "GA",
            province = "",
            postalCode = "",
            country = "US",
            geotag = "33.7673675,-84.42013",
            retired = false,
            contract = null,
            status = AssetStatus.Initialized,
            atDestination = false,
            createdBy = "0",
            updatedBy = "0",
            createdAt = LocalDateTime.now(),
            updatedAt = LocalDateTime.now(),
            active = true,
            customer = CustomerDto(customerId),
            site = SiteDto(siteId)
        )
    }

    fun createSiteDto(customerId: String): SiteDto {
        return SiteDto(
            ncrSiteId = "SIT-"+Random().nextInt(),
            customerId = customerId,
            name = "Site "+Random().nextInt()
        )
    }

    fun createTestCustomer(): CustomerDto {
        return RestAssured.given().contentType(ContentType.JSON)
            .auth().preemptive().oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole("ncr").build()))
            .body(createCustomerDto())
            .post("/customers")
            .then().log().all()
            .statusCode(200).extract().body().`as`(CustomerDto::class.java)
    }

    fun createTestSite(customerId: String): SiteDto {
        return RestAssured.given().contentType(ContentType.JSON)
            .auth().preemptive().oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole("ncr").build()))
            .body(createSiteDto(customerId))
            .post("/sites")
            .then().log().all()
            .statusCode(200).extract().body().`as`(SiteDto::class.java)
    }
}

@TestConfiguration
open class TestKeycloakConfiguration {
    @Bean
    open fun keycloakManagementService() : KeycloakManagementService = mock(KeycloakManagementService::class.java)
}