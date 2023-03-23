package com.r3.ncr.api.extensions

import com.r3.ncr.api.config.SecurityRole
import com.r3.ncr.api.exception.InvalidUserRoleException
import com.r3.ncr.cordapp.util.Parties
import net.corda.client.rpc.CordaRPCConnection
import java.security.Principal
import org.keycloak.KeycloakPrincipal
import org.keycloak.adapters.springsecurity.token.KeycloakAuthenticationToken
import org.springframework.security.core.Authentication
import org.springframework.security.core.context.SecurityContextHolder

fun Principal?.getName() = this?.let { (it as KeycloakAuthenticationToken).name } ?: "unknown"

fun getOrganisation(principal: Principal?): String {
    val keyCloakAuthToken = principal as KeycloakAuthenticationToken
    val keyCloakPrincipal = keyCloakAuthToken.principal as KeycloakPrincipal<*>
    val claims: MutableMap<String, Any> = keyCloakPrincipal.keycloakSecurityContext.token.otherClaims
    return (claims["organisation"] ?: "unknown") as String
}

fun getActionOwnerByRole(): String {
    val auth: Authentication = SecurityContextHolder.getContext().authentication
    val roles = auth.authorities.map { a -> a.toString() }
    return if(roles.contains(SecurityRole.NCR_ADMIN.roleName)){
        Parties.NCR.partyName
    }else {
        Parties.CLIENT.partyName
    }
}