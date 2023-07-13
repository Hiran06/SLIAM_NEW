package com.r3.ncr.api.service

import com.r3.ncr.api.dto.UserDto
import org.keycloak.representations.idm.GroupRepresentation
import org.keycloak.representations.idm.UserRepresentation
import javax.ws.rs.core.Response

interface KeycloakManagementService {
    fun createSubGroup(id: String, code: String, name: String?, parentGroupName: String)
    fun findAllGroups(): List<GroupRepresentation>
    fun createKeycloakUser(userDto: UserDto): Response
    fun isUserExist(email: String): Boolean
    fun getUserById(userId: String): UserRepresentation
    fun listActiveUser(firstResult: Int, maxResult: Int): List<UserRepresentation>
    fun updateUser(userId: String, modifiedUserDto: UserDto): UserRepresentation
    fun deleteUser(userId: String)
    fun getAuthenticCustomerId(): String?

    fun updateCredential(userId: String, modifiedUserDto: UserDto)
}