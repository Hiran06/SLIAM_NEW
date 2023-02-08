package com.r3.ncr.api.service

import com.r3.ncr.api.dto.UserDto
import com.r3.ncr.api.exception.KeycloakUserCreationFailedException
import com.r3.ncr.api.exception.UserAlreadyExistException
import org.keycloak.admin.client.Keycloak
import org.keycloak.representations.idm.CredentialRepresentation
import org.keycloak.representations.idm.UserRepresentation
import org.slf4j.Logger
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Value
import org.springframework.stereotype.Service
import java.util.*
import java.util.Collections.singletonMap
import javax.ws.rs.core.Response

interface UserService {

    fun createUser(userDto: UserDto): String
    fun getUserById(userId: String): UserRepresentation
    fun listActiveUser(): List<UserRepresentation>
    fun deleteUser(userId: String)
    fun updateUser(userId: String, modifiedUserDto: UserDto): UserRepresentation
}

@Service
class UserServiceImpl(private val keycloakManagementService: KeycloakManagementService,
                      private val keycloak: Keycloak,

                      @Value("\${keycloak.realm}")
                      private val realm: String) : UserService {

    private val logger: Logger = LoggerFactory.getLogger(UserService::class.java)

    override fun createUser(userDto: UserDto): String {
        if(keycloak.realm(realm).users().search(userDto.email).size > 0){
            throw UserAlreadyExistException("User already exists with email ${userDto.email}")
        }
        val response = this.createKeycloakUser(userDto)
        if(response.status < 200 || response.status >= 300){
            throw KeycloakUserCreationFailedException(response.status, response.statusInfo.toString(), "Keycloak user creation failed ${response.status} : ${response.statusInfo}")
        }
        return org.keycloak.admin.client.CreatedResponseUtil.getCreatedId(response)
    }

    private fun createKeycloakUser(userDto: UserDto): Response {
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
        kcUser.attributes = singletonMap ("customerId", listOf(userDto.customerId))

        return usersResource.create(kcUser)
    }

    private fun createPasswordCredentials(password: String?): CredentialRepresentation {
        val passwordCredentials = CredentialRepresentation()
        passwordCredentials.isTemporary = false
        passwordCredentials.type = CredentialRepresentation.PASSWORD
        passwordCredentials.value = password
        return passwordCredentials
    }

    override fun getUserById(userId: String): UserRepresentation = keycloak.realm(realm).users().get(userId).toRepresentation()

    override fun listActiveUser(): List<UserRepresentation> {
        return keycloak.realm(realm).users().search(null, null, null, true, null)
    }

    override fun updateUser(userId: String, modifiedUserDto: UserDto): UserRepresentation {
        val userResource = keycloak.realm(realm).users().get(userId);

        val userRepresentation = UserRepresentation()
        userRepresentation.firstName = modifiedUserDto.firstName
        userRepresentation.lastName = modifiedUserDto.lastName
        userRepresentation.attributes = singletonMap ("customerId", listOf(modifiedUserDto.customerId))
        userRepresentation.isEnabled = modifiedUserDto.isactive

        userResource.update(userRepresentation)
        return this.getUserById(userId)
    }

    override fun deleteUser(userId: String) {
        val userResource = keycloak.realm(realm).users()

        var user: UserRepresentation? = userResource.get(userId).toRepresentation()
        user?.isEnabled = false
        userResource.get(userId).update(user)
    }

}