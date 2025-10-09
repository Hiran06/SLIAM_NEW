package com.r3.ncr.api.controller

import com.r3.ncr.api.dto.ErrorCodes
import com.r3.ncr.api.dto.ErrorResponse
import com.r3.ncr.api.exception.ExceptionMessages
import com.r3.ncr.api.exception.McnAPIException
import com.r3.ncr.api.extensions.formatMessage
import com.r3.ncr.api.service.UserInfoService
import jakarta.servlet.http.HttpSession
import org.slf4j.Logger
import org.slf4j.LoggerFactory
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RestController

@RestController
class UserInfoController(
    private val userInfoService: UserInfoService
) {
    companion object {
        private val logger: Logger = LoggerFactory.getLogger(UserInfoController::class.java)
    }

    @GetMapping("/userinfo")
    fun userInfo(authentication: JwtAuthenticationToken, httpSession: HttpSession): ResponseEntity<Any?> {
        return try {
            val userInfoMap = userInfoService.userInfo(authentication)
            httpSession.setAttribute("loggedInUserDetails", userInfoMap)
            ResponseEntity(userInfoMap, HttpStatus.OK)
        }catch (me: McnAPIException){
            ResponseEntity(
                ErrorResponse(ErrorCodes.MCN_API_EXCEPTION, me.message),
                HttpStatus.INTERNAL_SERVER_ERROR
            )
        }
        catch (e: Exception) {
            logger.error(e.formatMessage())
            ResponseEntity(
                ErrorResponse(ErrorCodes.UNEXPECTED_SERVER_ERROR, ExceptionMessages.INTERNAL_ERROR),
                HttpStatus.INTERNAL_SERVER_ERROR
            )
        }
    }
}
