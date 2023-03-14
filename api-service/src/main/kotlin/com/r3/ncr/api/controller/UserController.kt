package com.r3.ncr.api.controller

import com.r3.ncr.api.dto.ErrorCodes
import com.r3.ncr.api.dto.ErrorResponse
import com.r3.ncr.api.dto.UserDto
import com.r3.ncr.api.dto.toUserDto
import com.r3.ncr.api.exception.KeycloakUserCreationFailedException
import com.r3.ncr.api.exception.UserAlreadyExistException
import com.r3.ncr.api.service.KeycloakManagementService
import org.keycloak.KeycloakPrincipal
import org.keycloak.authorization.client.util.HttpResponseException
import org.keycloak.representations.idm.UserRepresentation
import org.slf4j.Logger
import org.slf4j.LoggerFactory
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.orm.jpa.JpaObjectRetrievalFailureException
import org.springframework.security.core.context.SecurityContextHolder
import org.springframework.web.bind.annotation.*
import java.lang.IllegalStateException
import java.security.Principal

@RestController
@RequestMapping("/users")
class UserController(private var userService: KeycloakManagementService) {

    private val logger: Logger = LoggerFactory.getLogger(UserController::class.java)

    @PostMapping
    //@PreAuthorize("hasAuthority('ncr_admin')")
    fun createUser(principal: Principal?, @RequestBody userDto: UserDto): ResponseEntity<Any?> {
        return try {
            if (userService.isUserExist(userDto.email!!)) {
                throw UserAlreadyExistException("User already exists with email ${userDto.email}")
            }

            val response = userService.createKeycloakUser(userDto)
            if (response.status < 200 || response.status >= 300) {
                throw KeycloakUserCreationFailedException(
                    response.status,
                    response.statusInfo.toString(),
                    "Keycloak user creation failed ${response.status} : ${response.statusInfo}"
                )
            }
            ResponseEntity(
                userService.getUserById(org.keycloak.admin.client.CreatedResponseUtil.getCreatedId(response))
                    .toUserDto(), HttpStatus.OK
            )
        } catch (e: DataIntegrityViolationException) {
            ResponseEntity(
                ErrorResponse(
                    ErrorCodes.DUPLICATE_RECORD_ERROR, e.message,
                    (" Cause: " +  e.cause + " " + e.cause?.cause) ?: e.message
                ), HttpStatus.INTERNAL_SERVER_ERROR
            )
        }
    }

    @GetMapping
    //@PreAuthorize("hasAuthority('ncr_admin')")
    fun listActiveUser(): ResponseEntity<Any?> {
        logger.info("getting active user list")
        return try {
            val userList: List<UserRepresentation> = userService.listActiveUser(0, 9999)
            val userDtoList = userList.map { it.toUserDto() }.toMutableList()
            ResponseEntity(userDtoList, HttpStatus.OK)
        } catch (e: DataIntegrityViolationException) {
            ResponseEntity(
                ErrorResponse(
                    ErrorCodes.DUPLICATE_RECORD_ERROR, e.message,
                    (" Cause: " +  e.cause + " " + e.cause?.cause) ?: e.message
                ), HttpStatus.BAD_REQUEST
            )
        }
    }

    @GetMapping("/{userId}")
    //@PreAuthorize("hasAuthority('ncr_admin')")
    fun getUserById(@PathVariable userId: String): ResponseEntity<Any?> {
        logger.info("getting user by id $userId")
        return try {
            val user = userService.getUserById(userId)
            ResponseEntity(user.toUserDto(), HttpStatus.OK)
        } catch (e: Exception) {
            ResponseEntity(
                ErrorResponse(
                    ErrorCodes.RECORD_NOT_FOUND_ERROR, e.message,
                    (" Cause: " +  e.cause + " " + e.cause?.cause) ?: e.message
                ), HttpStatus.NOT_FOUND
            )
        }
    }

    @GetMapping("/profile")
    //@PreAuthorize("hasAuthority('ncr_admin') or hasAuthority('customer_user')")
    fun getUserProfile(principal: Principal?): ResponseEntity<Any> =
        try {
            val authentication = SecurityContextHolder.getContext().authentication
            val kPrincipal = authentication.principal;

            if (kPrincipal is KeycloakPrincipal<*>) {
                val token = kPrincipal.keycloakSecurityContext.token
                ResponseEntity(
                    UserDto(token.id, token.email, token.givenName, token.familyName, "", null, true),
                    HttpStatus.OK
                )
            } else {
                ResponseEntity(
                    ErrorResponse(ErrorCodes.REFRESH_TOKEN_ERROR, "Cannot verify user"),
                    HttpStatus.UNAUTHORIZED
                )
            }
        } catch (e: HttpResponseException) {
            logger.warn("Cannot authenticate user", e)
            ResponseEntity(
                ErrorResponse(
                    ErrorCodes.REFRESH_TOKEN_ERROR, e.message,
                    (" Cause: " +  e.cause + " " + e.cause?.cause) ?: e.message
                ), HttpStatus.UNAUTHORIZED
            )
        } catch (e: Exception) {
            logger.warn("Cannot authenticate user", e)
            ResponseEntity(
                ErrorResponse(
                    ErrorCodes.UNEXPECTED_SERVER_ERROR, e.message,
                    (" Cause: " +  e.cause + " " + e.cause?.cause) ?: e.message
                ), HttpStatus.UNAUTHORIZED
            )
        }

    @GetMapping("/logout")
    //@PreAuthorize("hasAuthority('ncr_admin')")
    fun logoutUser(): ResponseEntity<Any?> {
        logger.info("logout session")
        return try {
            val authentication = SecurityContextHolder.getContext().authentication
            val kPrincipal = authentication.principal;

            if (kPrincipal is KeycloakPrincipal<*>) {
                val token = kPrincipal.keycloakSecurityContext.tokenString
                val user = userService.logoutUserSession(token)
            }
            ResponseEntity("Session Expired", HttpStatus.OK)
        } catch (e: Exception) {
            ResponseEntity(
                ErrorResponse(
                    ErrorCodes.RECORD_NOT_FOUND_ERROR, e.message,
                    (" Cause: " +  e.cause + " " + e.cause?.cause) ?: e.message
                ), HttpStatus.NOT_FOUND
            )
        }
    }

    @PutMapping("/{userId}")
    //@PreAuthorize("hasAuthority('ncr_admin')")
    fun updateUser(
        principal: Principal?,
        @PathVariable userId: String,
        @RequestBody userDto: UserDto
    ): ResponseEntity<Any?> {
        logger.info("Updating user by id $userId")
        return try {
            val user = userService.updateUser(userId, userDto)
            ResponseEntity(user.toUserDto(), HttpStatus.OK)
        } catch (ex: Exception) {
            when (ex) {
                is IllegalAccessException, is IllegalStateException, is JpaObjectRetrievalFailureException -> {
                    ResponseEntity(
                        ErrorResponse(ErrorCodes.RECORD_NOT_FOUND_ERROR, ex.message, " Cause: " +  ex.cause + " " + ex.cause?.cause),
                        HttpStatus.NOT_FOUND
                    )
                }

                else -> ResponseEntity(
                    ErrorResponse(
                        ErrorCodes.INVALID_REQUEST_ERROR,
                        ex.message,
                        " Cause: " +  ex.cause + " " + ex.cause?.cause
                    ), HttpStatus.BAD_REQUEST
                )
            }
        }
    }

    @DeleteMapping("/{userId}")
    //@PreAuthorize("hasAuthority('ncr_admin')")
    fun deleteUserById(principal: Principal?, @PathVariable userId: String): ResponseEntity<Any> {
        logger.info("Deleting user by id $userId")
        return try {
            userService.deleteUser(userId)
            ResponseEntity("User deleted by id $userId", HttpStatus.OK)
        } catch (ex: Exception) {
            when (ex) {
                is IllegalAccessException, is IllegalStateException, is JpaObjectRetrievalFailureException -> {
                    ResponseEntity(
                        ErrorResponse(ErrorCodes.RECORD_NOT_FOUND_ERROR, ex.message, " Cause: " +  ex.cause + " " + ex.cause?.cause),
                        HttpStatus.NOT_FOUND
                    )
                }

                else -> ResponseEntity(
                    ErrorResponse(
                        ErrorCodes.INVALID_REQUEST_ERROR,
                        ex.message,
                        " Cause: " +  ex.cause + " " + ex.cause?.cause
                    ), HttpStatus.BAD_REQUEST
                )
            }
        }
    }

}
