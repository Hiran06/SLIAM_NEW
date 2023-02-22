package com.r3.manawan.api.extensions

import java.security.Principal
import org.keycloak.KeycloakPrincipal
import org.keycloak.adapters.springsecurity.token.KeycloakAuthenticationToken

fun Principal?.getName() = this?.let { (it as KeycloakAuthenticationToken).name } ?: "unknown"

fun getOrganisation(principal: Principal?): String{
    val keyCloakAuthToken = principal as KeycloakAuthenticationToken
    val keyCloakPrincipal = keyCloakAuthToken.principal as KeycloakPrincipal<*>
    val claims: MutableMap<String, Any> = keyCloakPrincipal.keycloakSecurityContext.token.otherClaims
    return (claims["organisation"] ?: "unknown") as String
}
