package com.r3.ncr.api.extensions

import com.r3.ncr.api.config.SecurityRole
import com.r3.ncr.api.dto.ErrorCodes
import com.r3.ncr.api.dto.ErrorResponse
import com.r3.ncr.api.exception.InvalidUserRoleException
import com.r3.ncr.cordapp.util.Parties
import net.corda.client.rpc.CordaRPCConnection
import org.apache.commons.lang3.time.DateUtils
import java.security.Principal
import org.keycloak.KeycloakPrincipal
import org.keycloak.adapters.springsecurity.token.KeycloakAuthenticationToken
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.security.core.Authentication
import org.springframework.security.core.context.SecurityContextHolder
import java.time.LocalDateTime
import java.time.ZoneId
import java.util.*
import kotlin.reflect.KProperty1

fun Principal?.getName() = this?.let { (it as KeycloakAuthenticationToken).name } ?: "unknown"

fun getOrganisation(principal: Principal?): String {
    val keyCloakAuthToken = principal as KeycloakAuthenticationToken
    val keyCloakPrincipal = keyCloakAuthToken.principal as KeycloakPrincipal<*>
    val claims: MutableMap<String, Any> = keyCloakPrincipal.keycloakSecurityContext.token.otherClaims
    return (claims["organisation"] ?: "unknown") as String
}

fun isCustomerUser(): Boolean {
    val auth: Authentication = SecurityContextHolder.getContext().authentication
    val roles = auth.authorities.map { a -> a.toString() }
    return roles.contains(SecurityRole.NCR_CLIENT.roleName)
}

@Suppress("UNCHECKED_CAST")
fun <R> readInstanceProperty(instance: Any, propertyName: String): R {
    val property = instance::class.members
        // don't cast here to <Any, R>, it would succeed silently
        .first { it.name == propertyName } as KProperty1<Any, *>
    // force a invalid cast exception if incorrect type here
    return property.get(instance) as R
}

private val dateFormats: Array<String> = arrayOf("yyyy-MM-dd HH:mm:ss", "yyyy-MM-dd", "yy/MM/dd")
fun String.toLocalDateTime(): LocalDateTime {
    val date: Date = DateUtils.parseDate(this, *dateFormats)
    return date.toInstant().atZone(ZoneId.systemDefault()).toLocalDateTime()
}

fun Exception.formatMessage(): String{
    val stackTrace = this.stackTrace[0]
    return " Cause: $this " + this.cause + " " + this.cause?.cause + " Trace: ${stackTrace.fileName}${stackTrace.methodName}${stackTrace.lineNumber}"
}