package com.r3.ncr.api.service

import com.r3.ncr.api.dto.LoginDto
import java.util.HashMap
import org.keycloak.authorization.client.AuthzClient
import org.keycloak.authorization.client.Configuration
import org.keycloak.authorization.client.util.Http
import org.keycloak.representations.AccessTokenResponse
import org.slf4j.Logger
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Value
import org.springframework.stereotype.Service

@Service
class LoginService(
    @Value("\${keycloak.auth-server-url}") private val authServerUrl: String,
    @Value("\${keycloak.realm}") private val realm: String,
    @Value("\${keycloak.resource}") private val clientId: String
    //@Value("\${keycloak.credentials.secret}") private val clientSecret: String
) {

    val logger: Logger = LoggerFactory.getLogger(LoginService::class.java)

    fun login(loginDto: LoginDto): AccessTokenResponse {
        logger.info("Logging in user: ${loginDto.username}")
        val authClient: AuthzClient = AuthzClient.create(buildConfiguration())
        return authClient.obtainAccessToken(
            loginDto.username,
            loginDto.password
        )
    }

    private fun buildConfiguration(): Configuration {
        val clientCredentials: MutableMap<String, Any> = HashMap()
        clientCredentials["grant_type"] = "password"
        clientCredentials["secret"] = ""
        return Configuration(
            authServerUrl, realm, clientId, clientCredentials, null
        )
    }

    fun refreshAccessToken(refreshToken: String): AccessTokenResponse {
        logger.info("Refreshing token : $refreshToken")
        val url = "$authServerUrl/realms/$realm/protocol/openid-connect/token"
        val http = Http(
            buildConfiguration()
        ) { _: Map<String?, List<String?>?>?, _: Map<String?, String?>? -> }
        return http.post<AccessTokenResponse>(url)
            .authentication()
            .client()
            .form()
            .param("grant_type", "refresh_token")
            .param("refresh_token", refreshToken)
            .param("client_id", clientId)
            .param("client_secret", "")
            .response()
            .json(AccessTokenResponse::class.java)
            .execute()
    }

    fun revokeAccessToken(accessToken: String): String {
        logger.info("accessToken : $accessToken")
        val url = "$authServerUrl/realms/$realm/protocol/openid-connect/revoke"
        val http = Http(
            buildConfiguration()
        ) { _: Map<String?, List<String?>?>?, _: Map<String?, String?>? -> }
        return http.post<String>(url)
            .authentication()
            .client()
            .form()
            .param("access_token", accessToken)
            .param("client_id", clientId)
            .param("client_secret", "")
            .param("token_type_hint", "access_token")
            .response()
            .execute()
    }

}
