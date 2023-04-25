package com.r3.ncr.api.dto

import com.fasterxml.jackson.annotation.JsonInclude
import com.fasterxml.jackson.annotation.JsonInclude.Include
import org.keycloak.representations.idm.UserRepresentation
import java.time.Instant
import java.time.LocalDateTime
import java.util.TimeZone

@JsonInclude(Include.NON_NULL)
data class UserDto(

    val id: String?,
    val email: String?,
    val password: String? = null,
    val firstName: String?,
    val lastName: String?,
    val userType: String? = null,
    val phone: String? = null,
    val customerId: String?,
    val createdAt: LocalDateTime?,
    val updatedAt: LocalDateTime?,
    val createdBy: String? = "0",
    val updatedBy: String? = "0",
    val active: Boolean?

) {
    constructor(
        id: String?,
        email: String?,
        firstName: String?,
        lastName: String?,
        customerId: String?,
        createdAt: LocalDateTime?,
        isactive: Boolean
    ) : this(id, email, null, firstName, lastName, null, null, customerId, createdAt, null, "", "", isactive)

    constructor(email: String, firstName: String?, lastName: String?) : this(
        "",
        email,
        null,
        firstName,
        lastName,
        null,
        null,
        "",
        null,
        null,
        "",
        "",
        true
    )
}

fun UserRepresentation.toUserDto(): UserDto = UserDto(
    id = id,
    email = email,
    firstName = firstName,
    lastName = lastName,
    customerId = attributes?.let{ attributes["customerId"]?.get(0) },
    createdAt = LocalDateTime.ofInstant(Instant.ofEpochMilli(createdTimestamp), TimeZone.getDefault().toZoneId()),
    isactive = isEnabled
)

