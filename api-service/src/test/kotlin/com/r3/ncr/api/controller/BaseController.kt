package com.r3.ncr.api.controller

import com.r3.ncr.api.config.SecurityRole
import com.r3.ncr.api.dto.*
import com.r3.ncr.api.model.enum.AssetType
import com.r3.ncr.api.model.enum.SiteStatus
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

    fun sampleContractDto(customerId: String, assets: List<AssetDto> = emptyList()): ContractDto {
        return ContractDto(
            id = UUID.randomUUID().toString(),
            contractNbr = "CTR-"+ Random().nextInt(),
            contractModifier = "R"+ Random().nextInt(),
            customer = CustomerDto(id = customerId),
            ncrId = "Test-"+ Random().nextInt(),
            startDate = LocalDate.now(),
            endDate = LocalDate.now().plusMonths(15),
            createdAt = LocalDateTime.now(),
            createdBy = "unknown",
            updatedAt = LocalDateTime.now(),
            updatedBy = "unknown",
            assets = assets
            //services = listOf(ServiceCategory.repairs, ServiceCategory.atm_installation, ServiceCategory.software_upgrade)
        )
    }

    fun sampleServiceProviderDto(providerNbr: String = "SP-" + Random().nextInt()): ServiceProviderDto {
        return ServiceProviderDto(
            providerNbr = providerNbr,
            providerName = "Test Bank 1",
            primaryEmail= "test@test.com",
            primaryPhone = "+1 425 9525 42",
            addressLine1 = "Test Address Line 1",
            addressLine2 = "Test Address Line 2",
            state = "California",
            city = "",
            province = "",
            postalCode = "154125",
            county = "TestCounty",
            country = "US",
            createdBy = "0",
            createdAt = LocalDateTime.now(),
            updatedAt = LocalDateTime.now(),
            active = true
        )
    }

    fun sampleCustomerDto(customerNbr: String = "CS-" + Random().nextInt()): CustomerDto {
        return CustomerDto(
            customerNbr = customerNbr,
            customerName = "Test Bank 1",
            contactPerson = "Test",
            primaryEmail= "test@test.com",
            primaryPhone = "+1 425 9525 42",
            hqAddressline1 = "Test Address Line 1",
            hqAddressline2 = "Test Address Line 2",
            hqState = "California",
            hqCity = "",
            hqProvince = "",
            hqPostalcode = "154125",
            hqCounty = "TestCounty",
            hqCountry = "US",
            createdBy = "0",
            createdAt = LocalDateTime.now(),
            updatedAt = LocalDateTime.now(),
            active = true
        )
    }

    fun sampleAssetDto(customerId: String,
                       siteId: String,
                       services: List<EntitlementDto>? = emptyList(),
                       itemInstance: String = "IT-ATM" + Random().nextInt(),
                       productId: String = "PR-ATM-" + Random().nextInt(),
                       serialNbr: String = "#SR-ATM-" + Random().nextInt()
    ): AssetDto {
        return AssetDto(
            id = UUID.randomUUID().toString(),
            assetType = AssetType.ATM,
            itemInstance = itemInstance,
            manufacturer = "Test Manufacturer",
            productId = productId,
            serialNbr = serialNbr,
            softwareKeyId = "v2.1",
            retired = false,
            status = AssetStatus.Initialized,
            atDestination = false,
            createdBy = "0",
            updatedBy = "0",
            createdAt = LocalDateTime.now(),
            updatedAt = LocalDateTime.now(),
            active = true,
            customer = CustomerDto(id = customerId),
            serviceProvider = null,
            site = SiteDto(id = siteId),
            scanLatitude = "13.24215",
            scanLongitude = "-80.523517",
            contracts = emptyList(),
            services = services?:emptyList()
        )
    }

    fun sampleSiteDto(customerId: String, ncrSiteId: String = "SIT-"+Random().nextInt()): SiteDto {
        return SiteDto(
            ncrSiteId = ncrSiteId,
            customer = CustomerDto(id = customerId),
            name = "Site "+Random().nextInt(),
            originalCorp = "TestCorp",
            branchNo = "BR-745128",
            siteStatus = SiteStatus.UnVerified,
            sitePulse = true,
            siteDuns = "Dn-325753",
            addressLine1 = "Test Address Line 1",
            addressLine2 = "Test Address Line 2",
            city = "Test City",
            state = "test state",
            province = "Test Province",
            postalCode = "37826561",
            county = "testCounty",
            country = "US",
            geotag = listOf("13.552667", "-80.462257"),
            serviceLocationCode = "SL-3985617",
            siteUsage = "",
            channelOrgCode = "ORG-3256",
            sitePrefLang = "EN",
            createdBy = "0",
            updatedBy = "0",
            createdAt = LocalDateTime.now(),
            updatedAt = LocalDateTime.now()
        )
    }

    fun createTestCustomer(): CustomerDto {
        return RestAssured.given().contentType(ContentType.JSON)
            .auth().preemptive().oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole(SecurityRole.NCR_ADMIN.roleName).build()))
            .body(sampleCustomerDto())
            .post("/customers")
            .then().log().all()
            .statusCode(200).extract().body().`as`(CustomerDto::class.java)
    }

    fun createTestSite(customerId: String): SiteDto {
        return RestAssured.given().contentType(ContentType.JSON)
            .auth().preemptive().oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole(SecurityRole.NCR_ADMIN.roleName).build()))
            .body(sampleSiteDto(customerId))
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