package com.r3.manawan.api.service

import com.r3.manawan.api.ApiApplication
import com.r3.manawan.api.dto.LoginDto
import com.tngtech.keycloakmock.api.KeycloakMock
import com.tngtech.keycloakmock.api.ServerConfig
import io.restassured.RestAssured
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.keycloak.representations.AccessTokenResponse
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.web.server.LocalServerPort
import org.springframework.test.context.junit.jupiter.SpringExtension

@ExtendWith(SpringExtension::class)
@SpringBootTest(classes = [ApiApplication::class], webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class LoginServiceTest {

    lateinit var mock: KeycloakMock

    @LocalServerPort
    val port = 0

    @BeforeEach
    fun setup() {
        RestAssured.enableLoggingOfRequestAndResponseIfValidationFails()
        RestAssured.port = port
        mock = KeycloakMock(ServerConfig.aServerConfig().withDefaultRealm("Manawan").build())
        mock.start()
    }

    @AfterEach
    fun clean() {
        mock.stop()
    }

    //@Test - currently only works against a real Keycloak as KeycloakMock doesn't support uma2 configuration (https://github.com/TNG/keycloak-mock/issues/43)
    fun testLogin() {
        val service = LoginService(
            "http://keycloak.dev.manawan-sandbox.com",
            "Manawan",
            "manawan-client"
        )
        val loginResponse: AccessTokenResponse = service.login(LoginDto("manawan-admin", "password"))
        Assertions.assertNotNull(loginResponse.token)
    }

    //@Test - currently only works against a real Keycloak as KeycloakMock doesn't support uma2 configuration (https://github.com/TNG/keycloak-mock/issues/43)
    fun testRefresh() {
        val service = LoginService(
            "http://keycloak.dev.manawan-sandbox.com",
            "Manawan",
            "manawan-client"
        )
        val loginResponse: AccessTokenResponse = service.login(LoginDto("manawan-admin", "password"))
        Assertions.assertNotNull(loginResponse.token)
        Assertions.assertNotNull(loginResponse.refreshToken)

        val refreshResponse: AccessTokenResponse = service.refreshAccessToken(loginResponse.refreshToken)
        Assertions.assertNotNull(refreshResponse.token)
        Assertions.assertNotEquals(loginResponse.token, refreshResponse.token)
    }
}