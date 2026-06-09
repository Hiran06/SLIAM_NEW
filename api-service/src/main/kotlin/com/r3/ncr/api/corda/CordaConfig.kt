package com.r3.ncr.api.corda

import com.r3.ncr.api.repository.*
import com.r3.ncr.api.service.*
import com.r3.ncr.api.service.export.*
import com.r3.ncr.api.service.export.macadd.MacAddBulkExporterImpl
import com.r3.ncr.api.service.export.macadd.MacAddBulkExporterV2
import com.r3.ncr.api.service.export.macterminate.MacTerminateBulkExporter
import com.r3.ncr.api.service.export.macterminate.MacTerminateBulkExporterImpl
import com.r3.ncr.api.service.export.macterminate.MacTerminateBulkExporterV2
import com.r3.ncr.api.service.support.CachingService
import com.r3.ncr.api.service.support.DataResetService
import com.r3.ncr.api.service.support.DataResetServiceImpl
import jakarta.persistence.EntityManager
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.beans.factory.annotation.Value
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.context.annotation.Profile
import org.springframework  .scheduling.concurrent.ThreadPoolTaskExecutor
import org.springframework.web.client.RestClient

@Configuration
@Profile("corda")
open class CordaConfig {

    @Value("\${mcn-source-base-url}")
    val baseUrl: String = "https://ao.portal.ncratleos.com/api/"

    @Value("\${mcn-source-api-key}")
    val apiKey: String = ""

    @Value("\${mcn-source-api-key-service}")
    val service: String = "SLIAM"

    @Bean
    open fun assetService(
        @Autowired nodeRPCConnection: NodeRPCConnection,
        @Autowired assetRepository: AssetRepository,
        @Autowired customerRepository: CustomerRepository,
        @Autowired siteRepository: SiteRepository,
        @Autowired contractRepository: ContractRepository,
        @Autowired contractAssetsRepository: ContractAssetsRepository,
        @Autowired assetClassServiceMapRepository: AssetClassServiceMapRepository,
        @Autowired entitlementRepository: EntitlementRepository,
        @Autowired suggestedEntitlementRepository: SuggestedEntitlementRepository,
        @Autowired assetServicesRawRepository: AssetServicesRawRepository,
        @Autowired serviceTagUpdatesRepository: ServiceTagUpdatesRepository,
        @Autowired siteNameUpdatesRepository: SiteNameUpdatesRepository,
        @Autowired userInfoService: UserInfoService,
        @Autowired serviceTypeRepository: ServiceTypeRepository
    ): AssetService {
        return AssetServiceImpl(
            assetRepository = assetRepository,
            customerRepository = customerRepository,
            contractRepository = contractRepository,
            contractAssetsRepository = contractAssetsRepository,
            siteRepository = siteRepository,
            assetClassServiceMapRepository = assetClassServiceMapRepository,
            ncrRpcConnection = nodeRPCConnection.ncrRpcConnection,
            customerRpcConnection = nodeRPCConnection.customerRpcConnection,
            entitlementRepository = entitlementRepository,
            suggestedEntitlementRepository = suggestedEntitlementRepository,
            assetServicesRawRepository = assetServicesRawRepository,
            serviceTagUpdatesRepository = serviceTagUpdatesRepository,
            siteNameUpdatesRepository = siteNameUpdatesRepository,
            userInfoService = userInfoService,
            serviceTypeRepository = serviceTypeRepository
        )
    }

    @Bean
    open fun contractService(
        @Autowired nodeRPCConnection: NodeRPCConnection,
        @Autowired assetRepository: AssetRepository,
        @Autowired contractRepository: ContractRepository,
        @Autowired customerRepository: CustomerRepository,
        @Autowired assetService: AssetService,
        @Autowired entitlementRepository: EntitlementRepository,
        @Autowired threadPoolTaskExecutor: ThreadPoolTaskExecutor,
        @Value("\${asset-flow-batch-count}") assetFlowBatchCount: Int = 150
    ): ContractService {
        return ContractServiceImpl(
            contractRepository,
            assetRepository,
            customerRepository,
            entitlementRepository,
            nodeRPCConnection.ncrRpcConnection,
            assetService,
            threadPoolTaskExecutor,
            assetFlowBatchCount
        )
    }

    @Bean
    open fun entitlementService(
        @Autowired nodeRPCConnection: NodeRPCConnection,
        @Autowired entitlementRepository: EntitlementRepository
    ): EntitlementService {
        return EntitlementServiceImpl(entitlementRepository, nodeRPCConnection.ncrRpcConnection)
    }

    @Bean
    open fun macMoveBulkExporter(
        @Autowired nodeRPCConnection: NodeRPCConnection,
        @Autowired cachingService: CachingService,
        @Autowired fileUploadLogService: FileUploadLogService
    ): MacMoveBulkExporter {
        return MacMoveBulkExporterImpl(
            nodeRPCConnection.ncrRpcConnection,
            cachingService,
            fileUploadLogService
        )
    }

//    @Bean
//    open fun macTerminateBulkExporter(
//        @Autowired nodeRPCConnection: NodeRPCConnection,
//        @Autowired assetServicesRawRepository: AssetServicesRawRepository,
//        @Autowired fileUploadLogService: FileUploadLogService
//    ): MacTerminateBulkExporter {
//        return MacTerminateBulkExporterImpl(
//            assetServicesRawRepository, nodeRPCConnection.ncrRpcConnection, fileUploadLogService
//        )
//    }

    @Bean
    open fun skippedAssetsExporter(
        @Autowired assetServicesRawRepository: AssetServicesRawRepository
    ): SkippedAssetsExporter {
        return SkippedAssetsExporterImpl(
            assetServicesRawRepository
        )
    }

    @Bean
    open fun customerListExporter(
        @Autowired customerRepository: CustomerRepository
    ): CustomerListExporter {
        return CustomerListExporterImpl(
            customerRepository
        )
    }

//    @Bean
//    open fun macAddBulkExporter(
//        @Autowired nodeRPCConnection: NodeRPCConnection,
//        @Autowired cachingService: CachingService,
//        @Autowired serviceCoverageRepository: ServiceCoverageRepository,
//        @Autowired contractRepository: ContractRepository,
//        @Autowired assetServicesRawRepository: AssetServicesRawRepository,
//        @Autowired suggestedEntitlementRepository: SuggestedEntitlementRepository,
//        @Autowired fileUploadLogService: FileUploadLogService
//    ): MacAddBulkExporterImpl {
//        return MacAddBulkExporterImpl(
//            nodeRPCConnection.ncrRpcConnection, cachingService, serviceCoverageRepository, contractRepository,
//            assetServicesRawRepository, suggestedEntitlementRepository, fileUploadLogService
//        )
//    }

    @Bean
    open fun macAddBulkExporter(
        @Autowired entityManager: EntityManager,
        @Autowired serviceCoverageRepository: ServiceCoverageRepository,
        @Autowired assetClassServiceMapRepository: AssetClassServiceMapRepository,
        @Autowired assetServicesRawRepository: AssetServicesRawRepository,
        @Autowired fileUploadLogService: FileUploadLogService
    ): MacAddBulkExporterV2 {
        return MacAddBulkExporterV2(
            entityManager,
            serviceCoverageRepository,
            assetClassServiceMapRepository,
            assetServicesRawRepository,
            fileUploadLogService
        )
    }

    @Bean
    open fun macTerminateBulkExporter(
        @Autowired entityManager: EntityManager,
        @Autowired assetServicesRawRepository: AssetServicesRawRepository,
        @Autowired fileUploadLogService: FileUploadLogService
    ): MacTerminateBulkExporterV2 {
        return MacTerminateBulkExporterV2(
            entityManager,
            assetServicesRawRepository,
            fileUploadLogService
        )
    }

    @Bean
    open fun ibAddEditBulkExporter(
        @Autowired serviceTagUpdatesRepository: ServiceTagUpdatesRepository
    ): IbAddEditBulkExporterImpl {
        return IbAddEditBulkExporterImpl(serviceTagUpdatesRepository
        )
    }

    @Bean
    open fun cdmAddEditFileCDMAddEditBulkExporter(
        @Autowired siteNameUpdatesRepository: SiteNameUpdatesRepository
    ): CDMAddEditBulkExporterImpl {
        return CDMAddEditBulkExporterImpl(siteNameUpdatesRepository
        )
    }

    @Bean
    open fun dataResetService(
        @Autowired nodeRPCConnection: NodeRPCConnection,
        @Autowired dateResetRepository: DateResetRepository,
        @Autowired cachingService: CachingService,
        @Autowired assetAuditService: AssetAuditService,
        @Value("\${onledger-truncate-tablenames}") onLedgerTruncateTableNames: String
    ): DataResetService {
        return DataResetServiceImpl(
            dateResetRepository = dateResetRepository,
            ncrRpcConnection = nodeRPCConnection.ncrRpcConnection,
            customerRpcConnection = nodeRPCConnection.customerRpcConnection,
            cachingService = cachingService,
            assetAuditService = assetAuditService,
            onLedgerTruncateTableNames=onLedgerTruncateTableNames,
        )
    }

    @Bean
    open fun restClient(): RestClient {
        return RestClient.builder()
            .baseUrl(baseUrl)
            .defaultHeader("Accept", "application/json")
            .defaultHeader("ao-api-key", apiKey)
            .defaultHeader("ao-api-key-service", service)
            .build()
    }

    @Bean
    open fun userInfoService(
        @Autowired mcnService: MCNService
    ): UserInfoService {
        return UserInfoServiceImpl(mcnService)
    }
}