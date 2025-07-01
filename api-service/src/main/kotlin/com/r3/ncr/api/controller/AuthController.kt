package com.r3.ncr.api.controller

import com.fasterxml.jackson.annotation.JsonInclude
import com.r3.ncr.api.dto.ErrorCodes
import com.r3.ncr.api.dto.ErrorResponse
import com.r3.ncr.api.dto.LoginDto
import com.r3.ncr.api.dto.RefreshTokenDto
import com.r3.ncr.api.exception.ExceptionMessages.Companion.AUTHENTICATION_ERROR
import com.r3.ncr.api.extensions.formatMessage
import com.r3.ncr.api.service.LoginService
import org.keycloak.admin.client.Keycloak
import org.keycloak.authorization.client.util.HttpResponseException
import org.keycloak.representations.AccessTokenResponse
import org.slf4j.Logger
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Value
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RestController
import com.r3.ncr.api.exception.ExceptionMessages.Companion.INTERNAL_ERROR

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
            logger.warn("Cannot authenticate user " + e.formatMessage())
            ResponseEntity(ErrorResponse(ErrorCodes.AUTHENTICATION_ERROR, AUTHENTICATION_ERROR), HttpStatus.UNAUTHORIZED)
        } catch (e: Exception) {
            logger.warn(e.formatMessage())
            ResponseEntity(ErrorResponse(ErrorCodes.UNEXPECTED_SERVER_ERROR, INTERNAL_ERROR), HttpStatus.UNAUTHORIZED)
        }

    @PostMapping("/refreshAccessToken")
    fun refreshAccessToken(@RequestBody refreshToken: RefreshTokenDto): ResponseEntity<Any> =
        try {
            logger.debug("Refreshing accessToken: $refreshToken")
            ResponseEntity(loginService.refreshAccessToken(refreshToken.refreshToken), HttpStatus.OK)
        } catch (e: HttpResponseException) {
            logger.warn("Refresh Token Error " + e.formatMessage())
            ResponseEntity(ErrorResponse(ErrorCodes.REFRESH_TOKEN_ERROR, AUTHENTICATION_ERROR), HttpStatus.UNAUTHORIZED)
        } catch (e: Exception) {
            logger.warn(e.formatMessage())
            ResponseEntity(ErrorResponse(ErrorCodes.UNEXPECTED_SERVER_ERROR, INTERNAL_ERROR), HttpStatus.UNAUTHORIZED)
        }

    @PostMapping("/logout")
    //@PreAuthorize("hasAuthority('ncr_admin')")
    fun logoutUser(@RequestBody refreshToken: RefreshTokenDto): ResponseEntity<Any?> {
        logger.info("logout session")
        return try {
            loginService.revokeRefreshToken(refreshToken.refreshToken)
            ResponseEntity("RefreshToken Expired", HttpStatus.OK)
        } catch (e: Exception) {
            logger.error(e.formatMessage())
            ResponseEntity(
                ErrorResponse(
                    ErrorCodes.RECORD_NOT_FOUND_ERROR, INTERNAL_ERROR
                ), HttpStatus.NOT_FOUND
            )
        }
    }
}

@JsonInclude(JsonInclude.Include.NON_NULL)
data class UserInfo(
    val firstName: String?,
    val lastName: String?,
    val email: String?,
    val customerId: String? = null,
    val customerNbr: String? = null
)