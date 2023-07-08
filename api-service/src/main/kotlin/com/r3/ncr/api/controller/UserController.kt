package com.r3.ncr.api.controller

import com.r3.ncr.api.config.UserGroup
import com.r3.ncr.api.dto.ErrorCodes
import com.r3.ncr.api.dto.ErrorResponse
import com.r3.ncr.api.dto.UserDto
import com.r3.ncr.api.dto.toUserDto
import com.r3.ncr.api.exception.KeycloakUserCreationFailedException
import com.r3.ncr.api.exception.UserAlreadyExistException
import com.r3.ncr.api.extensions.formatMessage
import com.r3.ncr.api.extensions.isCustomerUser
import com.r3.ncr.api.repository.CustomerRepository
import com.r3.ncr.api.service.KeycloakManagementService
import org.keycloak.KeycloakPrincipal
import org.keycloak.KeycloakSecurityContext
import org.keycloak.admin.client.Keycloak
import org.keycloak.authorization.client.util.HttpResponseException
import org.keycloak.representations.idm.GroupRepresentation
import org.keycloak.representations.idm.UserRepresentation
import org.slf4j.Logger
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Value
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.orm.jpa.JpaObjectRetrievalFailureException
import org.springframework.security.core.context.SecurityContextHolder
import org.springframework.web.bind.annotation.*
import java.security.Principal

@RestController
@RequestMapping("/users")
class UserController(
    private var userService: KeycloakManagementService,
    private var customerRepository: CustomerRepository,
    private val keycloak: Keycloak,
    @Value("\${keycloak.realm}")
    private val realm: String = "ncr"
) {

    private val logger: Logger = LoggerFactory.getLogger(UserController::class.java)

    @PostMapping
    //@PreAuthorize("hasAnyAuthority('ncr-client', 'ncr-admin')")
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
                    e.formatMessage()
                ), HttpStatus.INTERNAL_SERVER_ERROR
            )
        }
    }

    @GetMapping
    //@PreAuthorize("hasAnyAuthority('ncr-client', 'ncr-admin')")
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
                    e.formatMessage()
                ), HttpStatus.BAD_REQUEST
            )
        }
    }

    @GetMapping("/{userId}")
    //@PreAuthorize("hasAnyAuthority('ncr-client', 'ncr-admin')")
    fun getUserById(@PathVariable userId: String): ResponseEntity<Any?> {
        logger.info("getting user by id $userId")
        return try {
            val user = userService.getUserById(userId)
            ResponseEntity(user.toUserDto(), HttpStatus.OK)
        } catch (e: Exception) {
            ResponseEntity(
                ErrorResponse(
                    ErrorCodes.RECORD_NOT_FOUND_ERROR, e.message,
                    e.formatMessage()
                ), HttpStatus.NOT_FOUND
            )
        }
    }

    @GetMapping("/profile")
    //@PreAuthorize("hasAuthority('ncr_admin') or hasAuthority('customer_user')")
    fun getUserProfile(principal: Principal?): ResponseEntity<Any> =
        try {
            val authentication = SecurityContextHolder.getContext().authentication
            val kPrincipal = authentication.principal

            if (kPrincipal is KeycloakPrincipal<*>) {
                val token = (kPrincipal as KeycloakPrincipal<KeycloakSecurityContext>).keycloakSecurityContext.token
                val userGroups: List<GroupRepresentation> = keycloak.realm(realm).users().get(token.subject).groups()

                var userInfo = UserInfo(
                    firstName = token.givenName,
                    lastName = token.familyName,
                    email = token.email
                )

                if (isCustomerUser()) {
                    userGroups.find { it.path.startsWith("/" + UserGroup.NCR_CLIENT_GROUP.groupName) }?.let {
                        customerRepository.findByCustomerNbr(it.name.split("_")[0])?.let { customer ->
                            userInfo = userInfo.copy(
                                customerId = customer.id,
                                customerNbr = customer.customerNbr
                            )
                        }
                    }
                }

                ResponseEntity(userInfo, HttpStatus.OK)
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
                    e.formatMessage()
                ), HttpStatus.UNAUTHORIZED
            )
        } catch (e: Exception) {
            logger.warn("Cannot authenticate user", e)
            ResponseEntity(
                ErrorResponse(
                    ErrorCodes.UNEXPECTED_SERVER_ERROR, e.message,
                    e.formatMessage()
                ), HttpStatus.UNAUTHORIZED
            )
        }

    @PutMapping("/{userId}")
    //@PreAuthorize("hasAnyAuthority('ncr-client', 'ncr-admin')")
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
                        ErrorResponse(ErrorCodes.RECORD_NOT_FOUND_ERROR, ex.message, ex.formatMessage()),
                        HttpStatus.NOT_FOUND
                    )
                }

                else -> ResponseEntity(
                    ErrorResponse(
                        ErrorCodes.INVALID_REQUEST_ERROR,
                        ex.message,
                        ex.formatMessage()
                    ), HttpStatus.BAD_REQUEST
                )
            }
        }
    }

    @DeleteMapping("/{userId}")
    //@PreAuthorize("hasAnyAuthority('ncr-client', 'ncr-admin')")
    fun deleteUserById(principal: Principal?, @PathVariable userId: String): ResponseEntity<Any> {
        logger.info("Deleting user by id $userId")
        return try {
            userService.deleteUser(userId)
            ResponseEntity("User deleted by id $userId", HttpStatus.OK)
        } catch (ex: Exception) {
            when (ex) {
                is IllegalAccessException, is IllegalStateException, is JpaObjectRetrievalFailureException -> {
                    ResponseEntity(
                        ErrorResponse(ErrorCodes.RECORD_NOT_FOUND_ERROR, ex.message, ex.formatMessage()),
                        HttpStatus.NOT_FOUND
                    )
                }

                else -> ResponseEntity(
                    ErrorResponse(
                        ErrorCodes.INVALID_REQUEST_ERROR,
                        ex.message,
                        ex.formatMessage()
                    ), HttpStatus.BAD_REQUEST
                )
            }
        }
    }

    @PatchMapping("/{userId}/reset-credential")
    fun resetCredential(
        principal: Principal?,
        @PathVariable userId: String,
        @RequestBody userDto: UserDto
    ): ResponseEntity<Any?> {
        logger.info("Updating credentials of user by id $userId")
        return try {
            userService.updateCredential(userId, userDto)
            ResponseEntity("Credential Updated", HttpStatus.OK)
        } catch (ex: Exception) {
            when (ex) {
                is IllegalAccessException, is IllegalStateException, is JpaObjectRetrievalFailureException -> {
                    ResponseEntity(
                        ErrorResponse(ErrorCodes.RECORD_NOT_FOUND_ERROR, ex.message, ex.formatMessage()),
                        HttpStatus.NOT_FOUND
                    )
                }

                else -> ResponseEntity(
                    ErrorResponse(
                        ErrorCodes.INVALID_REQUEST_ERROR,
                        ex.message,
                        ex.formatMessage()
                    ), HttpStatus.BAD_REQUEST
                )
            }
        }
    }

    @PatchMapping("/reset-credential")
    fun resetLoggedInUserCredential(
        principal: Principal?,
        @RequestBody userDto: UserDto
    ): ResponseEntity<Any?> {
        val userId = principal?.name!!
        logger.info("Updating credentials of user by id $userId")
        return try {
            userService.updateCredential(userId, userDto)
            ResponseEntity("Credential Updated", HttpStatus.OK)
        } catch (ex: Exception) {
            when (ex) {
                is IllegalAccessException, is IllegalStateException, is JpaObjectRetrievalFailureException -> {
                    ResponseEntity(
                        ErrorResponse(ErrorCodes.RECORD_NOT_FOUND_ERROR, ex.message, ex.formatMessage()),
                        HttpStatus.NOT_FOUND
                    )
                }

                else -> ResponseEntity(
                    ErrorResponse(
                        ErrorCodes.INVALID_REQUEST_ERROR,
                        ex.message,
                        ex.formatMessage()
                    ), HttpStatus.BAD_REQUEST
                )
            }
        }
    }

}
