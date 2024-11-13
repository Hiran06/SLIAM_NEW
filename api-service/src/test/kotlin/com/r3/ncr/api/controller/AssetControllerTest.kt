package com.r3.ncr.api.controller

import com.r3.ncr.api.config.SecurityRole
import com.r3.ncr.api.dto.AssetDto
import com.r3.ncr.api.dto.CustomerDto
import com.r3.ncr.api.dto.toModel
import com.r3.ncr.api.model.enum.SiteStatus
import com.r3.ncr.cordapp.states.asset.AssetStatus
import com.tngtech.keycloakmock.api.TokenConfig
import io.restassured.RestAssured
import io.restassured.http.ContentType
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.util.UUID

class AssetControllerTest : BaseController() {

    @Test
    fun should_no_authentication_fails() {
        RestAssured.given().`when`().get("/assets").then().statusCode(401)
    }

    @Test
    fun should_get_asset_by_id_should_fail_because_does_not_exist() {
        // Given & When & Then
        RestAssured.given()
            .auth().preemptive().oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole(SecurityRole.NCR_ADMIN.roleName).build()))
            .`when`()
            .get("/assets/"+UUID.randomUUID())
            .then()
            .statusCode(404)
    }

}
