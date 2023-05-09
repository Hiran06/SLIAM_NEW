package com.r3.ncr.api.service

import com.r3.ncr.api.dto.SiteDto
import com.r3.ncr.api.dto.offledger.ValidateAddressResponse
import com.r3.ncr.api.model.Site
import com.r3.ncr.api.model.enum.SiteStatus
import com.tngtech.keycloakmock.api.KeycloakMock
import com.tngtech.keycloakmock.api.ServerConfig
import io.restassured.RestAssured
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.springframework.beans.factory.annotation.Value
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.test.mock.mockito.MockBean
import org.springframework.boot.web.server.LocalServerPort
import org.springframework.test.context.junit.jupiter.SpringExtension
import java.time.LocalDateTime
import java.util.*

@ExtendWith(SpringExtension::class)
@SpringBootTest(classes = [com.r3.ncr.api.NcrAppApplication::class], webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class OutboundApiServiceTest {

    lateinit var mock: KeycloakMock

    @LocalServerPort
    val port = 0

    @Value("\${validate-address-apikey}")
    val validateAddressAPIkey: String = ""

    @BeforeEach
    fun setup() {
        RestAssured.enableLoggingOfRequestAndResponseIfValidationFails()
        RestAssured.port = port
        mock = KeycloakMock(ServerConfig.aServerConfig().withDefaultRealm("ncr").build())
        mock.start()
    }

    @AfterEach
    fun clean() {
        mock.stop()
    }

    /*@Test
    fun validate_customer_site_address() {
        val response: ValidateAddressResponse? = OutboundApiServiceImpl(validateAddressAPIkey, true)
            .validateCustomerSiteAddress(prepareSiteModel())
        Assertions.assertNotNull(response)
        Assertions.assertNotNull(response?.responseId)
    }*/

    private fun prepareSiteModel(): Site {
        return Site(
            ncrSiteId = "ST-214898",
            customer = null,
            name = "Site "+ Random().nextInt(),
            originalCorp = "TestCorp",
            branchNo = "BR-745128",
            siteStatus = SiteStatus.UnVerified,
            sitePulse = true,
            siteDuns = "Dn-325753",
            addressLine1 = "1600 Amphitheatre Pkwy",
            addressLine2 = "Montan View",
            city = "CA",
            state = "CA",
            province = "",
            postalCode = "94043",
            county = null,
            country = "US",
            latitude = "13.552667",
            longitude = "-101.462257",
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

}