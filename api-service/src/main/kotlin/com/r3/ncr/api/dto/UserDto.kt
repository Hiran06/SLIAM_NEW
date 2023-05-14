package com.r3.ncr.api.dto

import com.fasterxml.jackson.annotation.JsonInclude
import com.fasterxml.jackson.annotation.JsonInclude.Include
import org.keycloak.representations.idm.UserRepresentation
import java.time.Instant
import java.time.LocalDateTime
import java.util.TimeZone

@JsonInclude(Include.NON_NULL)
data class UserDto(

    val id: String? = null,
    val email: String? = null,
    val password: String? = null,
    val firstName: String? = null,
    val lastName: String? = null,
    val userType: String? = null,
    val phone: String? = null,
    val customerId: String? = null,
    val createdAt: LocalDateTime? = null,
    val updatedAt: LocalDateTime? = null,
    val createdBy: String? = "0",
    val updatedBy: String? = "0",
    val active: Boolean? = null

)

fun UserRepresentation.toUserDto(): UserDto = UserDto(
    id = id,
    email = email,
    firstName = firstName,
    lastName = lastName,
    customerId = attributes?.let{ attributes["customerId"]?.get(0) },
    createdAt = LocalDateTime.ofInstant(Instant.ofEpochMilli(createdTimestamp), TimeZone.getDefault().toZoneId()),
    active = isEnabled
)

