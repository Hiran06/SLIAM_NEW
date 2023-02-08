package com.r3.ncr.api.service

import com.r3.ncr.api.dto.UserDto
import org.keycloak.admin.client.Keycloak
import org.keycloak.admin.client.resource.UserResource
import org.keycloak.admin.client.resource.UsersResource
import org.keycloak.authorization.client.AuthzClient
import org.keycloak.authorization.client.util.Http
import org.keycloak.representations.AccessTokenResponse
import org.keycloak.representations.idm.CredentialRepresentation
import org.keycloak.representations.idm.GroupRepresentation
import org.keycloak.representations.idm.UserRepresentation
import org.springframework.beans.factory.annotation.Value
import org.springframework.stereotype.Service
import java.time.Instant
import java.time.LocalDateTime
import java.util.Arrays
import java.util.Collections
import java.util.TimeZone
import javax.ws.rs.core.Response

interface KeycloakManagementService {
    fun createSubGroup(name: String, parentGroupName: String)
    fun findAllGroups(): List<GroupRepresentation>
    fun refreshAccessToken(refreshToken: String): AccessTokenResponse
    fun accessTokenByUsernameAndPassword(userName: String, password: String): AccessTokenResponse
}

@Service
open class KeycloakManagementServiceImpl (

    private val keycloak: Keycloak,

    @Value("\${keycloak.realm}")
    private val realm: String = "ncr",

    @Value("\${keycloak.auth-server-url}")
    private val authServerUrl: String,

    @Value("\${keycloak.resource}")
    private val clientId: String,

    @Value("\${keycloak.credentials.secret}")
    private val clientSecret: String

) : KeycloakManagementService {

    override fun createSubGroup(name: String, parentGroupName: String) {
        val group = GroupRepresentation()
        group.name = name
        group.singleAttribute("organisation", name)
        val parentGroupId = findAllGroups().filter { it.name.equals(parentGroupName) }.get(0).id
        keycloak
            .realm(realm)
            .groups()
            .group(parentGroupId)
            .subGroup(group)
            .close()
    }

    override fun findAllGroups(): List<GroupRepresentation> =
        keycloak
            .realm(realm)
            .groups()
            .groups()

    override fun accessTokenByUsernameAndPassword(userName: String, password: String): AccessTokenResponse {
        val authClient: AuthzClient = AuthzClient.create(buildConfiguration())
        return authClient.obtainAccessToken(userName,password)
    }

    private fun buildConfiguration(): org.keycloak.authorization.client.Configuration {
        val clientCredentials: MutableMap<String, Any> = HashMap()
        clientCredentials["grant_type"] = "password"
        clientCredentials["secret"] = clientSecret
        return org.keycloak.authorization.client.Configuration (
            authServerUrl, realm, clientId, clientCredentials, null
        )
    }

    override fun refreshAccessToken(refreshToken: String): AccessTokenResponse {
        val url = authServerUrl + "/realms/${realm}/protocol/openid-connect/token"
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
            .param("client_secret", clientSecret)
            .response()
            .json(AccessTokenResponse::class.java)
            .execute()
    }

}
