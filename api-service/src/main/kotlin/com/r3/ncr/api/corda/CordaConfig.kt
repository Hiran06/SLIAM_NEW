package com.r3.ncr.api.corda

import com.r3.ncr.api.repository.*
import com.r3.ncr.api.service.*
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.context.annotation.Profile

@Configuration
@Profile("corda")
open class CordaConfig {

    @Bean
    open fun assetService(@Autowired nodeRPCConnection: NodeRPCConnection,
                          @Autowired assetRepository: AssetRepository,
                          @Autowired customerRepository: CustomerRepository,
                          @Autowired serviceProviderRepository: ServiceProviderRepository,
                          @Autowired siteRepository: SiteRepository): AssetService {
        return AssetServiceImpl(assetRepository, customerRepository, serviceProviderRepository, siteRepository, nodeRPCConnection)
    }

    @Bean
    open fun contractService(@Autowired contractRepository: ContractRepository,
                             @Autowired serviceRepository: ServiceRepository,
                             @Autowired assetRepository: AssetRepository,
                             @Autowired customerRepository: CustomerRepository,
                             @Autowired contractDocRepository: ContractDocRepository,
                             @Autowired nodeRPCConnection: NodeRPCConnection
    ): ContractService {
        return ContractServiceImpl(contractRepository, serviceRepository, assetRepository, customerRepository, contractDocRepository, nodeRPCConnection)
    }

}