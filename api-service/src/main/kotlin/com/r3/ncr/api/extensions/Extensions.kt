
package com.r3.ncr.api.extensions

import com.r3.ncr.api.config.SecurityRole
import org.apache.commons.lang3.time.DateUtils
import org.keycloak.KeycloakPrincipal
import org.keycloak.adapters.springsecurity.token.KeycloakAuthenticationToken
import org.springframework.security.core.Authentication
import org.springframework.security.core.context.SecurityContextHolder
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken
import org.springframework.util.DigestUtils
import java.io.InputStream
import java.security.Principal
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.util.*
import kotlin.reflect.KProperty1

const val HEADER_PAGINATION_TOTAL_COUNT = "X-Total-Count"
const val HEADER_PAGINATION_PAGE_COUNT = "X-PAGE-Count"

fun Principal.getOrganisation(): String {
    return (((this as KeycloakAuthenticationToken).principal as KeycloakPrincipal<*>).keycloakSecurityContext.token.otherClaims["organisation"]
        ?: "unknown") as String
}

/*
fun Principal.loginId(): String {
    return ((this as KeycloakAuthenticationToken).principal as KeycloakPrincipal<*>).keycloakSecurityContext.token?.preferredUsername
        ?: this.name
}
*/

fun Principal.loginId(): String {
    return when (this) {
        is JwtAuthenticationToken -> {
            this.token.getClaimAsString("name") ?: this.name
        }
        is KeycloakAuthenticationToken -> {
            val principal = this.principal as KeycloakPrincipal<*>
            principal.keycloakSecurityContext.token?.preferredUsername ?: this.name
        }
        else -> this.name
    }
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
        "yy/MM/dd",
        "yyyy-MM-dd",
        "dd-MMM-yy",
        "dd-MMM-yyyy"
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
inline fun <reified T : Enum<T>> enumValueOfOrNull(name: String?, default: T? = null): T? {
    return enumValues<T>().find { it.name == name } ?: default
}

inline fun <reified T : Enum<T>> enumStatusValueOfOrNull(name: String?, default: T? = null): T? {
    return enumValues<T>().find { it.name.replace("_", " ") == name } ?: default
}

fun InputStream.checkSum(): String {
    return DigestUtils.md5DigestAsHex(this)
}

fun String.splitToArray(delimiter: String = ","): Array<String> = this.split(delimiter).toTypedArray()

fun String.splitToList(delimiter: String = ","): List<String> = this.split(delimiter)

fun String.toAssetClass(delimiter: String = "-"): String = this.split(delimiter)[0]


fun LocalDate.isBeforeOrEqual(date: LocalDate): Boolean {
    return this.isBefore(date) || this.isEqual(date)
}

fun LocalDate.isAfterOrEqual(date: LocalDate): Boolean {
    return this.isAfter(date) || this.isEqual(date)
}

fun String.toDate(): LocalDate?{
    return if(this.isNotBlank()){
        this.toLocalDateTime().toLocalDate()
    }else{
        null
    }
}