package com.r3.ncr.api.controller

import com.r3.ncr.api.service.UserInfoService
import jakarta.servlet.http.HttpSession
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RestController

@RestController
class UserInfoController(
    private val userInfoService: UserInfoService
) {

    @GetMapping("/userinfo")
    fun userInfo(authentication: JwtAuthenticationToken, httpSession: HttpSession): Map<String, Any?> {
        val userInfoMap = userInfoService.userInfo(authentication)
        httpSession.setAttribute("loggedInUserDetails", userInfoMap)
        return userInfoMap
    }
}
