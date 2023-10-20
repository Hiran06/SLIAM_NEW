package com.r3.ncr.api.corda

import com.r3.ncr.api.repository.*
import com.r3.ncr.api.service.*
import com.r3.ncr.api.service.export.*
import com.r3.ncr.api.service.support.CachingService
import net.corda.client.rpc.CordaRPCConnection
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.beans.factory.annotation.Value
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.context.annotation.Profile
import javax.persistence.EntityManager

@Configuration
@Profile("corda")
open class CordaConfig {

    @Bean
    open fun assetService(
        @Autowired nodeRPCConnection: NodeRPCConnection,
        @Autowired assetRepository: AssetRepository,
        @Autowired customerRepository: CustomerRepository,
        @Autowired siteRepository: SiteRepository,
        @Autowired contractRepository: ContractRepository,
        @Autowired assetClassServiceMapRepository: AssetClassServiceMapRepository
    ): AssetService {
        return AssetServiceImpl(
            assetRepository = assetRepository,
            customerRepository = customerRepository,
            contractRepository = contractRepository,
            siteRepository = siteRepository,
            assetClassServiceMapRepository = assetClassServiceMapRepository,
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
        @Autowired assetService: AssetService,
        @Value("\${asset-flow-batch-count}") assetFlowBatchCount: Int = 150
    ): ContractService {
        return ContractServiceImpl(
            contractRepository,
            assetRepository,
            customerRepository,
            nodeRPCConnection.ncrRpcConnection,
            assetService,
            assetFlowBatchCount
        )
    }

    @Bean
    open fun macMoveBulkExporter(
        @Autowired nodeRPCConnection: NodeRPCConnection
    ): MacMoveBulkExporter {
        return MacMoveBulkExporterImpl(
            nodeRPCConnection.ncrRpcConnection
        )
    }

    @Bean
    open fun macAddBulkExporter(
        @Autowired nodeRPCConnection: NodeRPCConnection,
        @Autowired cachingService: CachingService,
        @Autowired serviceCoverageRepository: ServiceCoverageRepository
    ): MacAddBulkExporterImpl {
        return MacAddBulkExporterImpl(
            nodeRPCConnection.ncrRpcConnection, cachingService, serviceCoverageRepository
        )
    }

    @Bean
    open fun ibAddEditBulkExporter(
        @Autowired nodeRPCConnection: NodeRPCConnection
    ): IbAddEditBulkExporterImpl {
        return IbAddEditBulkExporterImpl(
            nodeRPCConnection.ncrRpcConnection
        )
    }

}