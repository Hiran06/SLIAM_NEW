package com.r3.ncr.api.controller

import com.r3.ncr.api.dto.ErrorCodes
import com.r3.ncr.api.dto.ErrorResponse
import com.r3.ncr.api.dto.LoginDto
import com.r3.ncr.api.dto.RefreshTokenDto
import com.r3.ncr.api.service.KeycloakManagementService
import com.r3.ncr.api.service.LoginService
import org.keycloak.KeycloakPrincipal
import org.keycloak.KeycloakSecurityContext
import org.keycloak.authorization.client.util.HttpResponseException
import org.slf4j.Logger
import org.slf4j.LoggerFactory
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.security.access.prepost.PreAuthorize
import org.springframework.security.core.context.SecurityContextHolder
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RestController

@RestController
class AuthController(private val loginService: LoginService,
                     private var userService: KeycloakManagementService) {

    private val logger: Logger = LoggerFactory.getLogger(AuthController::class.java)

    @PostMapping("/login")
    fun login(@RequestBody loginDto: LoginDto): ResponseEntity<Any> =
        try {
            logger.info("Logging in user: ${loginDto.username}")
            ResponseEntity(loginService.login(loginDto), HttpStatus.OK)
        } catch (e: HttpResponseException) {
            logger.warn("Cannot authenticate user", e)
            ResponseEntity(ErrorResponse(ErrorCodes.AUTHENTICATION_ERROR, e.message), HttpStatus.UNAUTHORIZED)
        } catch (e: Exception) {
            logger.warn("Cannot authenticate user", e)
            ResponseEntity(ErrorResponse(ErrorCodes.UNEXPECTED_SERVER_ERROR, e.message), HttpStatus.UNAUTHORIZED)
        }

    @PostMapping("/refreshAccessToken")
    fun refreshAccessToken(@RequestBody refreshToken: RefreshTokenDto): ResponseEntity<Any> =
        try {
            logger.debug("Refreshing accessToken: $refreshToken")
            ResponseEntity(loginService.refreshAccessToken(refreshToken.refreshToken), HttpStatus.OK)
        } catch (e: HttpResponseException) {
            logger.warn("Cannot authenticate user", e)
            ResponseEntity(ErrorResponse(ErrorCodes.REFRESH_TOKEN_ERROR, e.message), HttpStatus.UNAUTHORIZED)
        } catch (e: Exception) {
            logger.warn("Cannot authenticate user", e)
            ResponseEntity(ErrorResponse(ErrorCodes.UNEXPECTED_SERVER_ERROR, e.message), HttpStatus.UNAUTHORIZED)
        }

    @GetMapping("/userinfo")
    //@PreAuthorize("hasAnyAuthority('ncr-client', 'ncr-admin')")
    fun getUser(): ResponseEntity<Any> =
        try {
            val authentication = SecurityContextHolder.getContext().getAuthentication();
            val principal = authentication.getPrincipal();

            if (principal is KeycloakPrincipal<*>) {
                val kPrincipal = principal as KeycloakPrincipal<KeycloakSecurityContext>
                val token = kPrincipal.keycloakSecurityContext.token
                ResponseEntity(UserInfo(token.givenName, token.familyName, token.email), HttpStatus.OK)
            } else
                ResponseEntity(
                    ErrorResponse(ErrorCodes.REFRESH_TOKEN_ERROR, "Cannot verify user"),
                    HttpStatus.UNAUTHORIZED
                )
        } catch (e: HttpResponseException) {
            logger.warn("Cannot authenticate user", e)
            ResponseEntity(ErrorResponse(ErrorCodes.REFRESH_TOKEN_ERROR, e.message), HttpStatus.UNAUTHORIZED)
        } catch (e: Exception) {
            logger.warn("Cannot authenticate user", e)
            ResponseEntity(ErrorResponse(ErrorCodes.UNEXPECTED_SERVER_ERROR, e.message), HttpStatus.UNAUTHORIZED)
        }

    @GetMapping("/logout")
    //@PreAuthorize("hasAuthority('ncr_admin')")
    fun logoutUser(): ResponseEntity<Any?> {
        logger.info("logout session")
        return try {
            val authentication = SecurityContextHolder.getContext().authentication
            val kPrincipal = authentication.principal;

            if (kPrincipal is KeycloakPrincipal<*>) {
                val token = kPrincipal.keycloakSecurityContext.tokenString
                val user = userService.logoutUserSession(token)
            }
            ResponseEntity("Session Expired", HttpStatus.OK)
        } catch (e: Exception) {
            ResponseEntity(
                ErrorResponse(
                    ErrorCodes.RECORD_NOT_FOUND_ERROR, e.message,
                    (" Cause: " +  e.cause + " " + e.cause?.cause) ?: e.message
                ), HttpStatus.NOT_FOUND
            )
        }
    }
}

data class UserInfo(
    val firstName: String,
    val lastName: String,
    val email: String
)