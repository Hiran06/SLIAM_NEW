package com.r3.manawan.api.service

import org.keycloak.representations.idm.GroupRepresentation

interface KeycloakManagementService {
    fun createSubGroup(name: String, parentGroupName: String)
    fun findAllGroups(): List<GroupRepresentation>
}
