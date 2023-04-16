package com.r3.ncr.api.corda

import com.r3.ncr.api.events.EventPublisher
import com.r3.ncr.api.repository.*
import com.r3.ncr.api.service.*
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
    open fun assetService(@Autowired assetRepository: AssetRepository,
                          @Autowired assetAuditService: AssetAuditService,
                          @Autowired serviceProviderRepository: ServiceProviderRepository,
                          @Autowired siteRepository: SiteRepository,
                          @Autowired eventPublisher: EventPublisher
    ): AssetService {
        return StubAssetService(assetRepository, assetAuditService, serviceProviderRepository, siteRepository, eventPublisher)
    }

    @Bean
    open fun contractService(@Autowired contractRepository: ContractRepository,
                             @Autowired assetRepository: AssetRepository,
                             @Autowired customerRepository: CustomerRepository,
                             @Autowired contractDocRepository: ContractDocRepository): ContractService {
        return StubContractService(contractRepository, assetRepository, customerRepository, contractDocRepository)
    }

}

