package com.r3.manawan.api.config

import com.r3.manawan.api.service.KeycloakManagementService
import com.r3.manawan.api.service.KeycloakManagementServiceImpl
import org.keycloak.adapters.springboot.KeycloakSpringBootConfigResolver
import org.keycloak.admin.client.Keycloak
import org.keycloak.admin.client.KeycloakBuilder
import org.springframework.beans.factory.annotation.Value
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.context.annotation.Profile

@Configuration
open class KeycloakConfig(
    @Value("\${keycloak.auth-server-url}")
    private val authServerUrl: String,

    @Value("\${keycloak.realm}")
    private val realm: String,

    @Value("\${keycloak.resource}")
    private val clientId: String
) {

    @Bean
    open fun keycloakConfigResolver(): KeycloakSpringBootConfigResolver {
        return KeycloakSpringBootConfigResolver()
    }

    @Bean
    open fun keycloakManagementService() : KeycloakManagementService {
        return KeycloakManagementServiceImpl(keycloak())
    }

    /*
   Client "manawan-client" needs service-account with at least
    "manage-realm", "manage-users" roles for "realm-management"
    */
    @Bean
    open fun keycloak(): Keycloak {
        return KeycloakBuilder.builder()
            .serverUrl(authServerUrl)
            .realm(realm)
            .clientId(clientId)
            .username("manawan-admin")
            .password("password")
            .build()
    }
}
