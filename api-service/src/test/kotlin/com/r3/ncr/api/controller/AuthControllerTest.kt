package com.r3.ncr.api.controller

import com.r3.ncr.api.dto.ErrorCodes
import com.r3.ncr.api.dto.LoginDto
import com.r3.ncr.api.dto.RefreshTokenDto
import io.restassured.RestAssured
import io.restassured.http.ContentType
import org.json.JSONObject
import org.junit.jupiter.api.Assertions
import org.junit.jupiter.api.Test

class AuthControllerTest : BaseController() {

   /*@Test
    fun login() {
        // Given & When & Then
        val response = RestAssured.given().contentType(ContentType.JSON)
            .body(LoginDto("admin", "admin"))
            .post("/login")
            .then().log().all()
            .statusCode(200).extract().body().asString()

        val jsonObj = JSONObject(response)
        Assertions.assertNotNull(jsonObj.getString("access_token"))
        Assertions.assertNotNull(jsonObj.getString("refresh_token"))
    }*/

    /*@Test
    fun refresh() {
        // Given & When & Then
        val loginResponse = RestAssured.given().contentType(ContentType.JSON)
            .body(LoginDto("admin", "admin"))
            .post("/login")
            .then().log().all()
            .statusCode(200).extract().body().asString()
        val jsonObj = JSONObject(loginResponse)
        val refreshToken: String = jsonObj.getString("refresh_token")

        val refreshErrorResponse = RestAssured.given().contentType(ContentType.JSON)
            .body(RefreshTokenDto(refreshToken + "xxxxx"))
            .post("/refreshAccessToken")
            .then().log().all()
            .statusCode(401).extract().body().asString()

        val errorJsonObj = JSONObject(refreshErrorResponse)
        Assertions.assertEquals(ErrorCodes.REFRESH_TOKEN_ERROR.code, errorJsonObj.getInt("code"))

        val refreshResponse = RestAssured.given().contentType(ContentType.JSON)
            .body(RefreshTokenDto(refreshToken))
            .post("/refreshAccessToken")
            .then().log().all()
            .statusCode(200).extract().body().asString()

        val refreshJsonObj = JSONObject(refreshResponse)
        Assertions.assertNotNull(refreshJsonObj.getString("access_token"))
        Assertions.assertNotNull(refreshJsonObj.getString("refresh_token"))
    }*/
}
