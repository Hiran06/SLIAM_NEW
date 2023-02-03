package com.r3.manawan.api.service

import org.keycloak.admin.client.Keycloak
import org.keycloak.representations.idm.GroupRepresentation
import org.springframework.beans.factory.annotation.Value

open class KeycloakManagementServiceImpl (
    private val keycloak: Keycloak
) : KeycloakManagementService {
    @Value("\${keycloak.realm}")
    private val realm: String = "Manawan"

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
}
