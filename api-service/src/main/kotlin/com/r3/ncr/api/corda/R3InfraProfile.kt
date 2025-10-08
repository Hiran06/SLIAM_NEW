package com.r3.ncr.api.corda

import com.r3.ncr.api.service.UserInfoService
import com.r3.ncr.api.service.UserInfoServiceImpl
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.context.annotation.Profile

@Configuration
@Profile("!ncrInfra")
open class R3InfraProfile {

    @Bean
    open fun userInfoService(): UserInfoService {
        return UserInfoServiceImpl(null ,false)
    }
}