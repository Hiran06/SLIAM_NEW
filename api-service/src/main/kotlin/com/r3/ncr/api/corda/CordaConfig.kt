package com.r3.ncr.api.corda

import com.r3.ncr.api.repository.AssetRepository
import com.r3.ncr.api.repository.ContractDocRepository
import com.r3.ncr.api.repository.ContractRepository
import com.r3.ncr.api.repository.ServiceRepository
import com.r3.ncr.api.service.*
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.context.annotation.Profile

@Configuration
@Profile("corda")
open class CordaConfig {

    @Bean
    open fun assetService(@Autowired nodeRPCConnection: NodeRPCConnection, @Autowired assetRepository: AssetRepository, @Autowired serviceRepository: ServiceRepository): AssetService {
        return AssetServiceImpl(assetRepository, serviceRepository, nodeRPCConnection)
    }

    @Bean
    open fun contractService(@Autowired nodeRPCConnection: NodeRPCConnection,
                             @Autowired contractRepository: ContractRepository,
                             @Autowired contractDocRepository: ContractDocRepository
    ): ContractService {
        return ContractServiceImpl(contractRepository, contractDocRepository, nodeRPCConnection)
    }

}