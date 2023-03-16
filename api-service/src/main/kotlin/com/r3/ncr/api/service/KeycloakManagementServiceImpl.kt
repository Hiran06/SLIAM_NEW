package com.r3.ncr.api.service

import com.r3.ncr.api.dto.UserDto
import org.keycloak.admin.client.Keycloak
import org.keycloak.representations.idm.CredentialRepresentation
import org.keycloak.representations.idm.GroupRepresentation
import org.keycloak.representations.idm.UserRepresentation
import org.springframework.beans.factory.annotation.Value
import java.util.*
import javax.ws.rs.core.Response

open class KeycloakManagementServiceImpl(
    private val keycloak: Keycloak,

    @Value("\${keycloak.realm}")
    private val realm: String = "ncr"

) : KeycloakManagementService {
    override fun isUserExist(email: String): Boolean {
        if (keycloak.realm(realm).users().search(email).size > 0) {
            return true
        }
        return false
    }

    override fun getUserById(userId: String): UserRepresentation {
        return keycloak.realm(realm).users().get(userId).toRepresentation()
    }

    override fun listActiveUser(firstResult: Int, maxResult: Int): List<UserRepresentation> {
        return keycloak.realm(realm).users().search(null, firstResult, maxResult, true, null)
    }

    override fun createSubGroup(code: String, name: String, parentGroupName: String) {
        val group = GroupRepresentation()
        group.name = code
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

    override fun createKeycloakUser(userDto: UserDto): Response {
        val usersResource = keycloak.realm(realm).users()
        val credentialRepresentation = createPasswordCredentials(userDto.password)
        val kcUser = UserRepresentation()
        kcUser.username = userDto.email
        kcUser.email = userDto.email
        kcUser.credentials = Collections.singletonList(credentialRepresentation)
        kcUser.firstName = userDto.firstName
        kcUser.lastName = userDto.lastName
        kcUser.isEmailVerified = true
        kcUser.isEnabled = true
        kcUser.attributes = Collections.singletonMap("customerId", listOf(userDto.customerId))

        return usersResource.create(kcUser)
    }

    private fun createPasswordCredentials(password: String?): CredentialRepresentation {
        val passwordCredentials = CredentialRepresentation()
        passwordCredentials.isTemporary = false
        passwordCredentials.type = CredentialRepresentation.PASSWORD
        passwordCredentials.value = password
        return passwordCredentials
    }

    override fun updateUser(userId: String, modifiedUserDto: UserDto): UserRepresentation {
        val userResource = keycloak.realm(realm).users().get(userId);

        val userRepresentation = UserRepresentation()
        userRepresentation.firstName = modifiedUserDto.firstName
        userRepresentation.lastName = modifiedUserDto.lastName
        userRepresentation.attributes = Collections.singletonMap("customerId", listOf(modifiedUserDto.customerId))
        userRepresentation.isEnabled = modifiedUserDto.active

        userResource.update(userRepresentation)
        return this.getUserById(userId)
    }

    override fun deleteUser(userId: String) {
        val userResource = keycloak.realm(realm).users()

        var user: UserRepresentation? = userResource.get(userId).toRepresentation()
        user?.isEnabled = false
        userResource.get(userId).update(user)
    }

    override fun logoutUserSession(token: String) {
        //keycloak.tokenManager().invalidate(token)
        // /auth/realms/{realmName}/protocol/openid-connect/revoke
    }

    /*override fun accessTokenByUsernameAndPassword(userName: String, password: String): AccessTokenResponse {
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
    }*/
}
