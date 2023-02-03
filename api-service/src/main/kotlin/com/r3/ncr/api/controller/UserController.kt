package com.r3.ncr.api.controller

import com.r3.ncr.api.dto.UserDto
import com.r3.ncr.api.dto.toModel
import com.r3.ncr.api.model.User
import com.r3.ncr.api.service.UserService
import org.slf4j.Logger
import org.slf4j.LoggerFactory
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.*

@RestController
@RequestMapping("/v1/users")
class UserController(private var userService: UserService) {

    private val logger: Logger = LoggerFactory.getLogger(UserController::class.java)

    @PostMapping
    //@PreAuthorize("hasAuthority('ncr')")
    fun createUser(@RequestBody userDto: UserDto): ResponseEntity<Any?> {
        val user = userService.createUser(userDto.toModel("0"))
        return try {
            ResponseEntity(user, HttpStatus.OK)
        } catch (e: DataIntegrityViolationException) {
            ResponseEntity(HttpStatus.BAD_REQUEST)
        }
    }

    @GetMapping
    fun listActiveUser(): ResponseEntity<List<User>?> {
        logger.info("getting active user list")
        return try {
            val userList = userService.listActiveUser()
            ResponseEntity(userList, HttpStatus.OK)
        } catch (e: DataIntegrityViolationException) {
            ResponseEntity(HttpStatus.BAD_REQUEST)
        }
    }

    @GetMapping("/{id}")
    fun getUserById(@PathVariable userId: String): ResponseEntity<Any?> {
        logger.info("getting user by id $userId")
        return try {
            val user = userService.getUserById(userId)
            ResponseEntity(user, HttpStatus.OK)
        } catch (e: DataIntegrityViolationException) {
            ResponseEntity(HttpStatus.BAD_REQUEST)
        }
    }

    @PutMapping("/{id}")
    fun updateUser(@PathVariable userId: String, @RequestBody userDto: UserDto): ResponseEntity<Any?> {
        logger.info("Updating user by id $userId")
        val user = userService.updateUser(userId, userDto.toModel("0"))
        return try {
            ResponseEntity(user, HttpStatus.OK)
        } catch (e: DataIntegrityViolationException) {
            ResponseEntity(HttpStatus.BAD_REQUEST)
        }
    }

    @DeleteMapping("/{id}")
    fun deleteUserById(@PathVariable userId: String): ResponseEntity<String> {
        logger.info("Deleting user by id $userId")
        return try {
            userService.deleteUser(userId)
            ResponseEntity("User deleted by id $userId", HttpStatus.OK)
        } catch (e: DataIntegrityViolationException) {
            ResponseEntity(HttpStatus.BAD_REQUEST)
        }
    }

}
