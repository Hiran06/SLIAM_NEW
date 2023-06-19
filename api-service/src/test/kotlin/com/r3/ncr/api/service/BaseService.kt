package com.r3.ncr.api.service

import com.r3.ncr.api.dto.*
import com.r3.ncr.api.model.Customer
import com.r3.ncr.api.model.Site
import com.r3.ncr.api.model.enum.SiteStatus
import com.r3.ncr.api.repository.AssetRepository
import com.r3.ncr.api.repository.ContractRepository
import com.r3.ncr.api.repository.CustomerRepository
import com.r3.ncr.api.repository.SiteRepository
import com.r3.ncr.api.service.support.CachingService
import com.r3.ncr.cordapp.states.contract.ContractStatus
import com.tngtech.keycloakmock.api.KeycloakMock
import com.tngtech.keycloakmock.api.ServerConfig
import io.restassured.RestAssured
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.extension.ExtendWith
import org.mockito.Mockito.mock
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.web.server.LocalServerPort
import org.springframework.test.annotation.DirtiesContext
import org.springframework.test.context.jdbc.Sql
import org.springframework.test.context.junit.jupiter.SpringExtension
import java.time.LocalDate
import java.time.LocalDateTime
import java.util.*

@ExtendWith(SpringExtension::class)
@SpringBootTest(classes = [com.r3.ncr.api.NcrAppApplication::class], webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.ANY)
@Sql(scripts = ["/cleanup-data.sql"])
abstract class BaseService {

    @Autowired
    lateinit var customerRepository: CustomerRepository

    @Autowired
    lateinit var siteRepository: SiteRepository

    @Autowired
    lateinit var assetRepository: AssetRepository

    @Autowired
    lateinit var cachingService: CachingService

    @LocalServerPort
    val port = 0

    @BeforeEach
    fun setup() {
        RestAssured.enableLoggingOfRequestAndResponseIfValidationFails()
        RestAssured.port = port
    }

    @AfterEach
    fun clean() {
        cachingService.purgeAllCache()
    }

    fun sampleContractDto(customerId: String, assets: List<AssetDto> = emptyList()): ContractDto {
        return ContractDto(
            id = UUID.randomUUID().toString(),
            contractNbr = Random().nextInt(9999999).toString(),
            contractModifier = "R"+Random().nextInt(99).toString(),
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

    fun sampleCustomerModel(customerNbr: String = "CS-" + Random().nextInt()): Customer {
        return Customer(
            customerNbr = customerNbr,
            customerName = "Test Bank 1",
            createdBy = "0",
            updatedBy = "0",
            createdAt = LocalDateTime.now(),
            isactive = true,
            isdeleted = false
        )
    }

    fun sampleSiteModel(customer: Customer, ncrSiteId: String = Random().nextInt(999999).toString()): Site {
        return Site(
            ncrSiteId = ncrSiteId,
            name = "Test Site",
            customer = customer,
            siteStatus = SiteStatus.Verified,
            addressLine1 = "Test Address Line 1",
            addressLine2 = "Test Address Line 2",
            city = "Test City",
            state = "test state",
            province = "Test Province",
            postalCode = "37826561",
            county = "testCounty",
            country = "US",
            latitude = "13.552667",
            longitude = "-80.462257",
            serviceLocationCode = "SL-3985617",
            createdBy = "0",
            updatedBy = "0",
            createdAt = LocalDateTime.now(),
            updatedAt = LocalDateTime.now()
        )
    }

}
