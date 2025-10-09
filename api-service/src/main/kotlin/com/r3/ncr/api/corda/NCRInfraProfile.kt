package com.r3.ncr.api.corda

import com.r3.ncr.api.service.MCNService
import com.r3.ncr.api.service.MCNServiceImpl
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.context.annotation.Profile
import org.springframework.web.client.RestClient

@Configuration
@Profile("ncrInfra")
open class NCRInfraProfile {

    @Bean
    open fun mcnService(
        @Autowired restClient: RestClient
    ): MCNService {
        return MCNServiceImpl(restClient ,true)
    }
}