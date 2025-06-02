package com.r3.ncr.api.controller

import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/api")
class UserInfoController {

    @GetMapping("/userinfo")
    fun userInfo(authentication: JwtAuthenticationToken): Map<String, Any?> {
        val jwt = authentication.token
        val roles = jwt.getClaimAsStringList("roles") ?: emptyList()
        val name = jwt.claims["name"]

        return mapOf(
            "name" to name,
            "roles" to roles
        )
    }
}
