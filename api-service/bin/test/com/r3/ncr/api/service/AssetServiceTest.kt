package com.r3.ncr.api.service

//import org.keycloak.representations.AccessTokenResponse
import com.r3.ncr.api.model.Asset
import io.restassured.RestAssured
import org.assertj.core.api.Assertions
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.mockito.kotlin.doNothing
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.test.mock.mockito.MockBean
import org.springframework.boot.web.server.LocalServerPort
import org.springframework.data.domain.Pageable
import org.springframework.test.context.junit.jupiter.SpringExtension
import java.util.*

@ExtendWith(SpringExtension::class)
@SpringBootTest(
    classes = [com.r3.ncr.api.NcrAppApplication::class],
    webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT
)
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

   /* @Test
    fun should_create_asset() {
        *//*val asset = Asset(UUID.randomUUID().toString(), "", "")
        doNothing().`when`(assetService).createAsset(asset)
        val returned = assetService.createAsset(asset)
        Assertions.assertThat(true)*//*
        //Assertions.assertThat(asset.id).isEqualTo(returned)
    }

    @Test
    fun should_get_asset_by_id() {

    }

    @Test
    fun should_list_active_asset() {

    }

    @Test
    fun should_list_asset_by_customer_id() {

    }

    @Test
    fun should_delete_asset() {

    }

    @Test
    fun should_update_asset() {

    }

    @Test
    fun should_get_asset_by_contract_id() {

    }*/

}