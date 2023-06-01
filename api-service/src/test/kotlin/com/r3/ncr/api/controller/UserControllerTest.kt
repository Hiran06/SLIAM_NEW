package com.r3.ncr.api.controller

import com.r3.ncr.api.config.SecurityRole
import com.r3.ncr.api.dto.UserDto
import com.tngtech.keycloakmock.api.TokenConfig
import io.restassured.RestAssured
import io.restassured.http.ContentType
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.util.UUID

class UserControllerTest : BaseController() {

    fun sampleUserDto(): UserDto {
        return UserDto(
            email = "test1@testsmtp.com",
            firstName = "Harry",
            lastName = "was")
    }

    @Test
    fun should_no_authentication_fails() {
        RestAssured.given().`when`().get("/users").then().statusCode(401)
    }

    /*@Test
    fun should_create_User() {
        // Given & When
        val user = RestAssured.given().contentType(ContentType.JSON)
            .auth().preemptive().oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole(SecurityRole.NCR_ADMIN.roleName).build()))
            .body(sampleUserDto())
            .post("/users")
            .then().log().all()
            .statusCode(200).extract().body().`as`(UserDto::class.java)
        // Then
        assertNotNull(user)
    }*/

    @Test
    fun should_get_user_by_id_should_fail_because_does_not_exist() {
        // Given & When & Then
        RestAssured.given()
            .auth().preemptive().oauth2(mock.getAccessToken(TokenConfig.aTokenConfig().withRealmRole(SecurityRole.NCR_ADMIN.roleName).build()))
            .`when`()
            .get("/users/"+UUID.randomUUID())
            .then()
            .statusCode(404)
    }

}
