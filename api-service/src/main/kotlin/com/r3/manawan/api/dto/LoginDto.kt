package com.r3.manawan.api.dto

open class LoginDto(
    val username: String,
    val password: String
)

open class RefreshTokenDto(
    val refreshToken: String
)
