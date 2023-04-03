package com.r3.ncr.api.controller

import com.r3.ncr.api.config.SecurityRole
import com.r3.ncr.api.dto.*
import com.r3.ncr.api.model.enum.AssetType
import com.r3.ncr.api.service.KeycloakManagementService
import com.r3.ncr.cordapp.states.asset.AssetStatus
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
import java.time.LocalDate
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

    fun createContractDto(customerId: String, assets: List<AssetDto> = emptyList()): ContractDto {
        return ContractDto(
            id = "",
            contractNbr = "CTR-"+ Random().nextInt(),
            customer = CustomerDto(customerId),
            ncrId = "NCR-"+ Random().nextInt(),
            startDate = LocalDate.now(),
            endDate = LocalDate.now().plusMonths(15),
            createdAt = LocalDateTime.now(),
            createdBy = "unknown",
            updatedAt = LocalDateTime.now(),
            updatedBy = "unknown",
            assets = assets,
            services = emptyList()
        )
    }

    fun createCustomerDto(customerNbr: String = "CS-" + Random().nextInt()): CustomerDto {
        return CustomerDto(
            customerNbr = customerNbr,
            customerName = "Test Bank 1"
        )
    }

    fun createAssetDto(customerId: String, siteId: String, services: List<ServiceDto>?): AssetDto {
        return AssetDto(
            "",
            AssetType.ATM,
            "IT-ATM" + Random().nextInt(),
            "NCR",
            "PR-ATM-" + Random().nextInt(),
            "#SR-ATM-" + Random().nextInt(),
            "v2.1",
            "NCR",
            false,
            AssetStatus.Initialized,
            false,
            "0",
            "0",
            LocalDateTime.now(),
            LocalDateTime.now(),
            true,
            CustomerDto(customerId),
            null,
            SiteDto(siteId),
            emptyList(),
            services?:emptyList()
        )
    }

    fun createSiteDto(customerId: String, ncrSiteId: String = "SIT-"+Random().nextInt()): SiteDto {
        return SiteDto(
            ncrSiteId = ncrSiteId,
            customerId = customerId,
            name = "Site "+Random().nextInt()
        )
    }

    fun createTestCustomer(): CustomerDto {
        return RestAssured.given().contentType(ContentType.JSON)
            .auth().preemptive().oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole(SecurityRole.NCR_ADMIN.roleName).build()))
            .body(createCustomerDto())
            .post("/customers")
            .then().log().all()
            .statusCode(200).extract().body().`as`(CustomerDto::class.java)
    }

    fun createTestSite(customerId: String): SiteDto {
        return RestAssured.given().contentType(ContentType.JSON)
            .auth().preemptive().oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole(SecurityRole.NCR_ADMIN.roleName).build()))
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