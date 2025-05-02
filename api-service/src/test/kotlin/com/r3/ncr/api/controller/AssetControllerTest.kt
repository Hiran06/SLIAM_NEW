package com.r3.ncr.api.controller

import com.r3.ncr.api.config.SecurityRole
import com.tngtech.keycloakmock.api.TokenConfig
import io.restassured.RestAssured
import org.junit.jupiter.api.Test
import java.util.*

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
