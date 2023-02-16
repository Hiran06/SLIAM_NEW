package com.r3.ncr.api.config

import com.r3.ncr.api.service.KeycloakManagementService
import com.r3.ncr.api.service.KeycloakManagementServiceImpl
import org.keycloak.OAuth2Constants
import org.keycloak.adapters.springboot.KeycloakSpringBootConfigResolver
import org.keycloak.admin.client.Keycloak
import org.keycloak.admin.client.KeycloakBuilder
import org.slf4j.Logger
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Value
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration

@Configuration
open class KeycloakConfig(
    @Value("\${keycloak.auth-server-url}")
    private val authServerUrl: String,

    @Value("\${keycloak.realm}")
    private val realm: String,

    @Value("\${keycloak.resource}")
    private val clientId: String,

    @Value("\${keycloak.credentials.secret}")
    private val clientSecret: String
) {

    private val logger: Logger = LoggerFactory.getLogger(KeycloakConfig::class.java)

    @Bean
    open fun keycloakConfigResolver(): KeycloakSpringBootConfigResolver {
        return KeycloakSpringBootConfigResolver()
    }

    @Bean
    open fun keycloakManagementService() : KeycloakManagementService {
        return KeycloakManagementServiceImpl(keycloak())
    }

    /**
        TODO::Client "ncr-client" needs service-account with at least
        "manage-realm", "manage-users" roles for "realm-management"
    **/
    @Bean
    open fun keycloak(): Keycloak {
        return KeycloakBuilder.builder()
            .serverUrl(authServerUrl)
            .realm(realm)
            .clientId(clientId)

            .clientSecret(clientSecret)
            .grantType(OAuth2Constants.CLIENT_CREDENTIALS)
            /*
            .username("ncr-admin")
            .password("password")
            */
            .build()
    }

}
