package com.r3.ncr.api.controller

import com.r3.ncr.api.config.KeycloakConfig
import com.r3.ncr.api.dto.ErrorCodes
import com.r3.ncr.api.dto.ErrorResponse
import com.r3.ncr.api.dto.LoginDto
import com.r3.ncr.api.dto.RefreshTokenDto
import com.r3.ncr.api.service.KeycloakManagementService
import com.r3.ncr.api.service.LoginService
import org.keycloak.KeycloakPrincipal
import org.keycloak.authorization.client.util.HttpResponseException
import org.slf4j.Logger
import org.slf4j.LoggerFactory
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.security.core.context.SecurityContextHolder
import org.springframework.web.bind.annotation.*

@RestController
@RequestMapping("/v1")
class AuthController(private val loginService: LoginService, private val keycloakManagementService: KeycloakManagementService) {

    private val logger: Logger = LoggerFactory.getLogger(AuthController::class.java)

    @PostMapping("/login")
    fun login(@RequestBody loginDto: LoginDto): ResponseEntity<Any> =
        try {
            logger.info("Logging in user: ${loginDto.username}")
            ResponseEntity(loginService.login(loginDto), HttpStatus.OK)
        } catch (e: HttpResponseException) {
            logger.warn("Cannot authenticate user", e)
            ResponseEntity(ErrorResponse(ErrorCodes.AUTHENTICATION_ERROR, e.message +" Cause: "+ e.cause), HttpStatus.UNAUTHORIZED)
        } catch (e: Exception) {
            logger.warn("Cannot authenticate user", e)
            ResponseEntity(ErrorResponse(ErrorCodes.UNEXPECTED_SERVER_ERROR, e.message +" Cause: "+ e.cause), HttpStatus.UNAUTHORIZED)
        }

    @PostMapping("/refreshAccessToken")
    fun refreshAccessToken(@RequestBody refreshToken: RefreshTokenDto): ResponseEntity<Any> =
        try {
            logger.debug("Refreshing accessToken: $refreshToken")
            ResponseEntity(keycloakManagementService.refreshAccessToken(refreshToken.refreshToken), HttpStatus.OK)
        } catch (e: HttpResponseException) {
            logger.warn("Cannot authenticate user", e)
            ResponseEntity(ErrorResponse(ErrorCodes.REFRESH_TOKEN_ERROR, e.message +" Cause: "+ e.cause), HttpStatus.UNAUTHORIZED)
        } catch (e: Exception) {
            logger.warn("Cannot authenticate user", e)
            ResponseEntity(ErrorResponse(ErrorCodes.UNEXPECTED_SERVER_ERROR, e.message +" Cause: "+ e.cause), HttpStatus.UNAUTHORIZED)
        }
}
