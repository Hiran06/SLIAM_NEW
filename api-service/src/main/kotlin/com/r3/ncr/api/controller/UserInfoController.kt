package com.r3.ncr.api.controller

import com.r3.ncr.api.service.UserInfoService
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RestController

@RestController
class UserInfoController(
    private val userInfoService: UserInfoService
) {

    @GetMapping("/userinfo")
    fun userInfo(@AuthenticationPrincipal authentication: JwtAuthenticationToken): Map<String, Any?> {
        return userInfoService.userInfo(authentication)
    }
}
