package com.r3.ncr.api.service

import com.r3.ncr.api.dto.LoginDto
import org.keycloak.representations.AccessTokenResponse
import org.slf4j.Logger
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service

@Service
class LoginService (private val keycloakManagementService: KeycloakManagementService){

    val logger: Logger = LoggerFactory.getLogger(LoginService::class.java)

    fun login(loginDto: LoginDto): AccessTokenResponse {
        logger.info("Logging in user: ${loginDto.username}")
        return keycloakManagementService.accessTokenByUsernameAndPassword(loginDto.username, loginDto.password)
    }


}
