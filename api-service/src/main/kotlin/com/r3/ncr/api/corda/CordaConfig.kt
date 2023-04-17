package com.r3.ncr.api.corda

import com.r3.ncr.api.events.EventPublisher
import com.r3.ncr.api.repository.*
import com.r3.ncr.api.service.*
import net.corda.client.rpc.CordaRPCConnection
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
                          @Autowired assetAuditService: AssetAuditService,
                          @Autowired customerRepository: CustomerRepository,
                          @Autowired serviceProviderRepository: ServiceProviderRepository,
                          @Autowired siteRepository: SiteRepository,
                          @Autowired eventPublisher: EventPublisher
    ): AssetService {
        return AssetServiceImpl(assetRepository, assetAuditService, serviceProviderRepository, siteRepository, nodeRPCConnection.ncrRpcConnection, nodeRPCConnection.customerRpcConnection, eventPublisher)
    }

    @Bean
    open fun contractService(@Autowired nodeRPCConnection: NodeRPCConnection,
                             @Autowired contractRepository: ContractRepository,
                             @Autowired assetRepository: AssetRepository,
                             @Autowired customerRepository: CustomerRepository,
                             @Autowired contractDocRepository: ContractDocRepository
    ): ContractService {
        return ContractServiceImpl(contractRepository, assetRepository, customerRepository, contractDocRepository, nodeRPCConnection.ncrRpcConnection, nodeRPCConnection.customerRpcConnection)
    }

}