package com.r3.ncr.api.controller

import com.r3.ncr.api.config.SecurityRole
import com.r3.ncr.api.config.UserGroup
import com.r3.ncr.api.dto.*
import com.r3.ncr.api.extensions.formatMessage
import com.r3.ncr.api.service.LoginService
import org.keycloak.KeycloakPrincipal
import org.keycloak.KeycloakSecurityContext
import org.keycloak.admin.client.Keycloak
import org.keycloak.authorization.client.util.HttpResponseException
import org.keycloak.representations.AccessTokenResponse
import org.keycloak.representations.idm.GroupRepresentation
import org.slf4j.Logger
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Value
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.security.core.context.SecurityContextHolder
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RestController
import java.security.Principal

@RestController
class AuthController(private val loginService: LoginService,
                     private val keycloak: Keycloak,
                     @Value("\${keycloak.realm}")
                     private val realm: String = "ncr") {

    private val logger: Logger = LoggerFactory.getLogger(AuthController::class.java)

    @PostMapping("/login")
    fun login(@RequestBody loginDto: LoginDto): ResponseEntity<Any> =
        try {
            logger.info("Logging in user: ${loginDto.username}")
            val response: AccessTokenResponse = loginService.login(loginDto)
            ResponseEntity(response, HttpStatus.OK)
        } catch (e: HttpResponseException) {
            logger.warn("Cannot authenticate user", e)
            ResponseEntity(ErrorResponse(ErrorCodes.AUTHENTICATION_ERROR, e.formatMessage()), HttpStatus.UNAUTHORIZED)
        } catch (e: Exception) {
            logger.warn("Cannot authenticate user", e)
            ResponseEntity(ErrorResponse(ErrorCodes.UNEXPECTED_SERVER_ERROR, e.formatMessage()), HttpStatus.UNAUTHORIZED)
        }

    @PostMapping("/refreshAccessToken")
    fun refreshAccessToken(@RequestBody refreshToken: RefreshTokenDto): ResponseEntity<Any> =
        try {
            logger.debug("Refreshing accessToken: $refreshToken")
            ResponseEntity(loginService.refreshAccessToken(refreshToken.refreshToken), HttpStatus.OK)
        } catch (e: HttpResponseException) {
            logger.warn("Cannot authenticate user", e)
            ResponseEntity(ErrorResponse(ErrorCodes.REFRESH_TOKEN_ERROR, e.formatMessage()), HttpStatus.UNAUTHORIZED)
        } catch (e: Exception) {
            logger.warn("Cannot authenticate user", e)
            ResponseEntity(ErrorResponse(ErrorCodes.UNEXPECTED_SERVER_ERROR, e.formatMessage()), HttpStatus.UNAUTHORIZED)
        }

    @PostMapping("/logout")
    //@PreAuthorize("hasAuthority('ncr_admin')")
    fun logoutUser(@RequestBody refreshToken: RefreshTokenDto): ResponseEntity<Any?> {
        logger.info("logout session")
        return try {
            val user = loginService.revokeRefreshToken(refreshToken.refreshToken)
            ResponseEntity("RefreshToken Expired", HttpStatus.OK)
        } catch (e: Exception) {
            ResponseEntity(
                ErrorResponse(
                    ErrorCodes.RECORD_NOT_FOUND_ERROR, e.message, e.formatMessage()
                ), HttpStatus.NOT_FOUND
            )
        }
    }
}

data class UserInfo(
    val firstName: String?,
    val lastName: String?,
    val email: String?,
    val customerId: String? = null
)