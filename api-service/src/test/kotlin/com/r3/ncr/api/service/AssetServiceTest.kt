package com.r3.ncr.api.service

import com.r3.ncr.api.dto.AssetDto
import com.r3.ncr.api.model.enum.AssetType
import com.r3.ncr.cordapp.states.asset.AssetStatus
import io.restassured.RestAssured
import org.junit.After
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.extension.ExtendWith
import org.mockito.Mockito
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.test.mock.mockito.MockBean
import org.springframework.boot.web.server.LocalServerPort
import org.springframework.test.context.jdbc.Sql
import org.springframework.test.context.junit.jupiter.SpringExtension
import java.time.LocalDateTime
import java.util.*

@ExtendWith(SpringExtension::class)
@SpringBootTest(classes = [com.r3.ncr.api.NcrAppApplication::class], webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.ANY)
@Sql(scripts = ["/cleanup-data.sql"])
class AssetServiceTest {

    @LocalServerPort
    val port = 0

    @MockBean
    private lateinit var assetService: AssetService

    @BeforeEach
    fun setup() {
        RestAssured.enableLoggingOfRequestAndResponseIfValidationFails()
        RestAssured.port = port
    }

    @AfterEach
    fun clean() {}

    private fun prepareSampleAsset(): AssetDto {
        return AssetDto(
            assetType = AssetType.ATM,
            itemInstance = Random().nextInt(99999999).toString(),
            productId = "235-"+Random().nextInt(999)+"-"+Random().nextInt(999),
            serialNbr = Random().nextInt(99).toString()+"-"+Random().nextInt(99999999),
            softwareKeyId = "v2.1",
            retired = false,
            status = AssetStatus.Initialized,
            atDestination = false,
            createdBy = "0",
            updatedBy = "0",
            createdAt = LocalDateTime.now(),
            updatedAt = LocalDateTime.now(),
            active = true,
            customer = null,
            site = null,
            scanLatitude = "13.24215",
            scanLongitude = "-80.523517",
            contracts = emptyList(),
            services = emptyList()
        )
    }

    @After
    fun validate() {
        Mockito.validateMockitoUsage()
    }

}