package com.r3.ncr.api.service

import com.r3.ncr.api.model.User
import com.r3.ncr.api.repository.UserRepository
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.stereotype.Service
import java.time.LocalDateTime
import java.util.UUID

interface UserService {

    fun createUser(user: User): User
    fun getUserById(userId: String): User
    fun listActiveUser(): List<User>
    fun deleteUser(userId: String)
    fun updateUser(userId: String, user: User): User
}


@Service
class UserServiceImpl(val userRepository: UserRepository) : UserService {

    override fun createUser(user: User): User {
        if (userRepository.findByEmail(user.email).isPresent)
            throw DataIntegrityViolationException("User already exists with email ${user.email}")

        val newId = UUID.randomUUID()
        return userRepository.save(user.copy(id = newId.toString()))
    }

    override fun getUserById(userId: String): User = userRepository.findById(userId).get()

    override fun listActiveUser(): List<User> {
        return userRepository.listActiveUser().toList()
    }

    override fun updateUser(userId: String, modifiedUser: User): User {
        val user = userRepository.getOne(userId);
        user.copy(name = modifiedUser.name,
            email = modifiedUser.email,
            updatedBy = modifiedUser.updatedBy,
            updatedAt = LocalDateTime.now(),
            phone = modifiedUser.phone
        )
        return userRepository.save(user)
    }

    override fun deleteUser(userId: String) {
        userRepository.deleteUser(userId)
    }

}