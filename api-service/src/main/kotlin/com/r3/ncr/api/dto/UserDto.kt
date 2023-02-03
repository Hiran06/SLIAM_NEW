package com.r3.ncr.api.dto

import com.r3.ncr.api.model.User
import java.time.LocalDateTime

data class UserDto(

    val id: String?,
    val email: String,
    val name: String,
    val userType: String,
    val phone: String,
    val customerId: Int?,
    val createdAt: LocalDateTime?,
    val updatedAt: LocalDateTime?,
    val createdBy: String = "0",
    val updatedBy: String = "0",
    val isactive: Boolean?

)

fun UserDto.toModel(createdBy: String) = User(
        id = id,
        name = name,
        email = email,
        customerId = customerId,
        userType = userType,
        phone = phone,
        createdBy = createdBy,
        updatedBy = updatedBy,
        createdAt = createdAt?: LocalDateTime.now(),
        updatedAt = updatedAt?: LocalDateTime.now(),
        isactive = isactive?: true
    )