package com.r3.ncr.api.extensions

import com.r3.ncr.api.config.SecurityRole
import com.r3.ncr.api.config.UserGroup
import org.apache.commons.lang3.time.DateUtils
import org.keycloak.KeycloakPrincipal
import org.keycloak.adapters.springsecurity.token.KeycloakAuthenticationToken
import org.keycloak.representations.idm.GroupRepresentation
import org.springframework.security.core.Authentication
import org.springframework.security.core.context.SecurityContextHolder
import org.springframework.util.DigestUtils
import java.io.InputStream
import java.security.Principal
import java.time.LocalDateTime
import java.time.ZoneId
import java.util.*
import kotlin.reflect.KProperty1
import org.keycloak.KeycloakSecurityContext as KeycloakSecurityContext1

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

fun String.toLocalDateTime(
    dateFormats: Array<String> = arrayOf(
        "yyyy-MM-dd HH:mm:ss",
        "yyyy-MM-dd",
        "yy/MM/dd",
        "dd-MMM-yyyy",
        "dd-MMM-yy"
    )
): LocalDateTime {
    val date: Date = DateUtils.parseDate(this, *dateFormats)
    return date.toInstant().atZone(ZoneId.systemDefault()).toLocalDateTime()
}

fun Exception.formatMessage(): String {
    val stackTrace: StackTraceElement? = if (this.stackTrace.isNotEmpty()) this.stackTrace[0] else null
    return " Cause: $this " + (this.cause?.let {
        it.toString() + " " + (it.cause ?: "")
    } ?: "") + " Trace: C-${stackTrace?.fileName} M-${stackTrace?.methodName} L-${stackTrace?.lineNumber}"
}

fun <E> List<E>?.isNullOrEmpty(): Boolean {
    return this == null || this.isEmpty()
}

/**
 * Returns an enum entry with the specified name or `null` if no such entry was found.
 */
inline fun <reified T : Enum<T>> enumValueOfOrNull(name: String?): T? {
    return enumValues<T>().find { it.name == name }
}

fun InputStream.checkSum(): String {
    return DigestUtils.md5DigestAsHex(this)
}

fun String.splitToArray(delimiter: String = ","): Array<String> = this.split(delimiter).toTypedArray()

fun String.splitToList(delimiter: String = ","): List<String> = this.split(delimiter)