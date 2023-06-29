package com.r3.ncr.api.corda

import com.r3.ncr.api.events.EventPublisher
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
    open fun assetService(
        @Autowired nodeRPCConnection: NodeRPCConnection,
        @Autowired assetRepository: AssetRepository,
        @Autowired customerRepository: CustomerRepository,
        @Autowired siteRepository: SiteRepository,
        @Autowired contractRepository: ContractRepository
    ): AssetService {
        return AssetServiceImpl(
            assetRepository = assetRepository,
            contractRepository = contractRepository,
            customerRepository = customerRepository,
            siteRepository = siteRepository,
            ncrRpcConnection = nodeRPCConnection.ncrRpcConnection,
            customerRpcConnection = nodeRPCConnection.customerRpcConnection
        )
    }

    @Bean
    open fun contractService(
        @Autowired nodeRPCConnection: NodeRPCConnection,
        @Autowired assetRepository: AssetRepository,
        @Autowired contractRepository: ContractRepository,
        @Autowired customerRepository: CustomerRepository,
        @Autowired assetService: AssetService
    ): ContractService {
        return ContractServiceImpl(
            contractRepository,
            assetRepository,
            customerRepository,
            nodeRPCConnection.ncrRpcConnection,
            assetService
        )
    }

}