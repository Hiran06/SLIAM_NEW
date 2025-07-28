package com.r3.ncr.api.service

import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken

interface UserInfoService {
    fun userInfo(authentication: JwtAuthenticationToken): Map<String, Any?>
    }

open class UserInfoServiceImpl: UserInfoService {
    override fun userInfo(authentication: JwtAuthenticationToken): Map<String, Any?> {
        val jwt = authentication.token
        val roles = jwt.getClaimAsStringList("roles") ?: emptyList()
        val name = jwt.claims["name"]
        val emailId = jwt.claims["unique_name"]
        return mapOf(
            "name" to name,
            "roles" to roles,
            "emailId" to emailId
        )
    }

}