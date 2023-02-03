package com.r3.ncr.api.corda

import com.r3.ncr.api.repository.UserRepository
import com.r3.ncr.api.service.UserService
import com.r3.ncr.api.service.UserServiceImpl
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.beans.factory.annotation.Value
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.context.annotation.Profile

@Configuration
@Profile("!corda")
open class DevelopmentConfig {

    @Value("\${keycloak.auth-server-url}")
    val authServerUrl: String = ""

    @Value("\${keycloak.realm}")
    val realm: String = "ncr"

    @Value("\${keycloak.resource}")
    val clientId: String = "ncr-client"

    @Bean
    open fun userService(@Autowired repo: UserRepository): UserService {
        return UserServiceImpl(repo)
    }

}

