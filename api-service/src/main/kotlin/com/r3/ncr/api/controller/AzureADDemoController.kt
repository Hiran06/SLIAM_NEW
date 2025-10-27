package com.r3.ncr.api.controller


import org.slf4j.Logger
import org.slf4j.LoggerFactory
import org.springframework.security.access.prepost.PreAuthorize
import org.springframework.web.bind.annotation.*
import org.springframework.security.core.Authentication
import org.springframework.security.core.GrantedAuthority
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken

@RestController
@RequestMapping("/api")
open class AzureADDemoController {

    private val logger: Logger = LoggerFactory.getLogger(AzureADDemoController::class.java)


    @PreAuthorize("hasAuthority('ncr-admin')")
    @GetMapping("/welcomeAdmin")
    fun welcomeAdmin(authentication: JwtAuthenticationToken): String {
        return "NCR Admin! Welcome to the Azure Active Directory Protected SLiAM API"
    }

    @PreAuthorize("hasAuthority('ncr-client')")
    @GetMapping("/welcomeUser")
    fun welcomeUser(authentication: JwtAuthenticationToken): String {
        return "NCR Client! Welcome to the Azure Active Directory Protected SLiAM API"
    }

    @GetMapping("/authorities")
    fun getAuthorities(authentication: Authentication): List<String> {
        return authentication.authorities.map { it.authority }
    }
}