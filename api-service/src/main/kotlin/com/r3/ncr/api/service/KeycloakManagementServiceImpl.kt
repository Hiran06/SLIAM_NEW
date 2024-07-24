package com.r3.ncr.api.service

import com.r3.ncr.api.config.SecurityRole
import com.r3.ncr.api.config.UserGroup
import com.r3.ncr.api.dto.UserDto
import com.r3.ncr.api.health.LogExecutionTime
import com.r3.ncr.api.repository.CustomerRepository
import org.keycloak.KeycloakPrincipal
import org.keycloak.KeycloakSecurityContext
import org.keycloak.admin.client.Keycloak
import org.keycloak.representations.idm.CredentialRepresentation
import org.keycloak.representations.idm.GroupRepresentation
import org.keycloak.representations.idm.UserRepresentation
import org.springframework.beans.factory.annotation.Value
import org.springframework.security.core.context.SecurityContextHolder
import java.util.*
import javax.ws.rs.core.Response

open class KeycloakManagementServiceImpl(
    private val keycloak: Keycloak,

    private var customerRepository: CustomerRepository,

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

    private fun customerGroupName(customerNbr: String, customerName: String): String = customerNbr + "_" + customerName

    override fun listActiveUser(firstResult: Int, maxResult: Int): List<UserRepresentation> {
        return keycloak.realm(realm).users().search(null, firstResult, maxResult, true, null)
    }

    @LogExecutionTime
    override fun createCustomerSubGroup(nbr: String, name: String, parentGroupName: String) {
        val parentGroupId = keycloak
            .realm(realm)
            .groups()
            .groups(parentGroupName, 0, 1).first().id

        val group = GroupRepresentation()
        group.name = customerGroupName(nbr, name)
        group.singleAttribute("org-name", name)
        group.singleAttribute("org-code", nbr)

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

        val realmRoles = mutableListOf<String>()
        val groups = mutableListOf<String>()
        if (userDto.customerId?.isNotBlank() == true) {
            val customer = customerRepository.findById(userDto.customerId).orElseThrow {
                error("Customer with Id:${userDto.customerId} does not exist")
            }
            kcUser.attributes = Collections.singletonMap("customerId", listOf(userDto.customerId))
            //val roleId = keycloak.realm(realm).roles().get(SecurityRole.NCR_CLIENT.roleName).toRepresentation().id
            realmRoles.add(SecurityRole.NCR_CLIENT.roleName)
            groups.add(
                "/" + UserGroup.NCR_CLIENT_GROUP.groupName + "/" + customerGroupName(
                    customer.customerNbr!!,
                    customer.customerName!!
                )
            )
        } else {
            //val roleId = keycloak.realm(realm).roles().get(SecurityRole.NCR_ADMIN.roleName).toRepresentation().id
            realmRoles.add(SecurityRole.NCR_ADMIN.roleName)
            groups.add("/" + UserGroup.NCR_GROUP.groupName + "/" + "ncr-admins")
        }
        kcUser.groups = groups
        kcUser.realmRoles = realmRoles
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
        val userResource = keycloak.realm(realm).users().get(userId)

        val userRepresentation = UserRepresentation()
        userRepresentation.firstName = modifiedUserDto.firstName
        userRepresentation.lastName = modifiedUserDto.lastName
        userRepresentation.attributes = Collections.singletonMap("customerId", listOf(modifiedUserDto.customerId))
        userRepresentation.isEnabled = modifiedUserDto.active

        userResource.update(userRepresentation)
        return this.getUserById(userId)
    }

    override fun updateCredential(userId: String, modifiedUserDto: UserDto) {
        keycloak.realm(realm).users().get(userId).resetPassword(createPasswordCredentials(modifiedUserDto.password))
    }

    override fun deleteUser(userId: String) {
        val userResource = keycloak.realm(realm).users()

        val user: UserRepresentation? = userResource.get(userId).toRepresentation()
        user?.isEnabled = false
        userResource.get(userId).update(user)
    }

    override fun getAuthenticCustomerNbr(): String? {
        val authentication = SecurityContextHolder.getContext().authentication
        val kPrincipal = authentication.principal

        if (kPrincipal is KeycloakPrincipal<*>) {
            val token = (kPrincipal as KeycloakPrincipal<KeycloakSecurityContext>).keycloakSecurityContext.token
            val userGroups: List<GroupRepresentation> = keycloak.realm(realm).users().get(token.subject).groups()

            val customerGroup = userGroups.first { it.path.startsWith("/" + UserGroup.NCR_CLIENT_GROUP.groupName) }
            return customerGroup.name.split("_")[0]
        }
        return null
    }

}
