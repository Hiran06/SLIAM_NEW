package com.r3.ncr.api.controller

import com.r3.ncr.api.config.SecurityRole
import com.r3.ncr.api.dto.ContractDto
import com.r3.ncr.api.dto.ContractHistoryDto
import com.r3.ncr.api.dto.toModel
import com.r3.ncr.api.model.Asset
import com.r3.ncr.api.model.ContractAssets
import com.r3.ncr.api.model.Site
import com.r3.ncr.api.model.enum.SiteStatus
import com.r3.ncr.api.repository.ContractRepository
import com.r3.ncr.api.repository.CustomerRepository
import com.r3.ncr.api.service.ContractService
import com.r3.ncr.cordapp.states.asset.AssetServiceStatus
import com.r3.ncr.cordapp.states.asset.AssetStatus
import com.tngtech.keycloakmock.api.TokenConfig
import io.restassured.RestAssured
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import java.time.LocalDateTime
import java.util.*

class ContractControllerTest : BaseController() {

    @Autowired
    lateinit var contractService: ContractService

    @Test
    fun should_no_authentication_fails() {
        RestAssured.given().`when`().get("/contracts").then().statusCode(401)
    }

    @Test
    fun should_list_contract() {
        // Given
        val customer = customerRepository.save(sampleCustomerDto().toModel("0"))
        val site = siteRepository.save(sampleSiteDto(customer.id!!).toModel(createdBy = "0", customerId = customer.id!!))

        val assetId = UUID.randomUUID().toString()
        val asset = Asset(
            id = assetId,
            itemInstance = Random().nextInt(99999999).toString(),
            productId = "2350-" + Random().nextInt(9999) + "-" + Random().nextInt(9999),
            serialNbr = "134-" + Random().nextInt(99999),
            createdAt = LocalDateTime.now(),
            updatedAt = LocalDateTime.now(),
            atDestination = false,
            createdBy = "0",
            customer = customer,
            site = site,
            isretired = false,
            updatedBy = "0",
            softwareKeyId = "v1.02",
            scanLongitude = "32.32632",
            scanLatitude = "-94.21521",
            status = AssetStatus.Initialized
        )

        assetRepository.save(asset)
        contractRepository.save(
            sampleContractDto(customer.id!!).toModel(
                createdBy = "0",
                assets = mutableSetOf(
                    ContractAssets(
                        assetId = assetId,
                        status = AssetServiceStatus.ACTIVE,
                        createdAt = LocalDateTime.now()
                    )
                )
            )
        )

        // When
        val contractResult = RestAssured.given()
            .auth().preemptive().oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole(SecurityRole.NCR_ADMIN.roleName).build()))
            .get("/contracts")
            .then().log().all()
            .statusCode(200).extract().body().`as`(Array<ContractDto>::class.java)

        // Then
        assertTrue(contractResult.isNotEmpty())
    }

    @Test
    fun should_get_contract_by_id_should_fail_because_does_not_exist() {
        // Given & When & Then
        RestAssured.given()
            .auth().preemptive().oauth2(
                mock.getAccessToken(
                    TokenConfig.aTokenConfig().withRealmRole(SecurityRole.NCR_ADMIN.roleName).build()
                )
            )
            .`when`()
            .get("/contracts/" + UUID.randomUUID())
            .then()
            .statusCode(404)
    }

    @Test
    fun should_list_contract_update_history() {
        // Given
        val customer = customerRepository.save(sampleCustomerDto().toModel("0"))
        val site = siteRepository.save(sampleSiteDto(customer.id!!).toModel(createdBy = "0", customerId = customer.id!!))

        val assetId = UUID.randomUUID().toString()
        val asset = Asset(
            id = assetId,
            itemInstance = Random().nextInt(99999999).toString(),
            productId = Random().nextInt(9999).toString() + "-" + Random().nextInt(9999) + "-" + Random().nextInt(9999),
            serialNbr = Random().nextInt(99).toString() + "-" + Random().nextInt(99999),
            createdAt = LocalDateTime.now(),
            updatedAt = LocalDateTime.now(),
            atDestination = false,
            createdBy = "0",
            customer = customer,
            site = site,
            isretired = false,
            updatedBy = "0",
            softwareKeyId = "v1.02",
            scanLongitude = "32.32632",
            scanLatitude = "-94.21521",
            status = AssetStatus.Initialized
        )

        assetRepository.save(asset)
        val contract = sampleContractDto(customer.id!!).toModel(
            createdBy = "0",
            assets = mutableSetOf(
                ContractAssets(
                    assetId = assetId,
                    status = AssetServiceStatus.ACTIVE,
                    createdAt = LocalDateTime.now()
                )
            )
        )
        contractService.onLedgerContractCreateUpdate(contract.id!!, contract)

        // When
        val contractResult = RestAssured.given()
            .auth().preemptive().oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole(SecurityRole.NCR_ADMIN.roleName).build()))
            .get("/contracts/${contract.id}/history")
            .then().log().all()
            .statusCode(200).extract().body().`as`(Array<ContractHistoryDto>::class.java)

        // Then
        assertTrue(contractResult.isNotEmpty())
    }

}
