package com.r3.ncr.api.dto

open class LoginDto(
    val username: String,
    val password: String
)

open class RefreshTokenDto(
    val refreshToken: String
)
