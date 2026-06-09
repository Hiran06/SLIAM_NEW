package com.r3.ncr.api.corda

import com.r3.ncr.api.repository.*
import com.r3.ncr.api.service.*
import com.r3.ncr.api.service.export.*
import com.r3.ncr.api.service.export.macadd.MacAddBulkExporterV2
import com.r3.ncr.api.service.export.macterminate.MacTerminateBulkExporterV2
import com.r3.ncr.api.service.support.CachingService
import com.r3.ncr.api.service.support.DataResetService
import com.r3.ncr.api.service.support.StubDataResetService
import jakarta.persistence.EntityManager
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.beans.factory.annotation.Value
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.context.annotation.Profile
import org.springframework.web.client.RestClient

@Configuration
@Profile("!corda")
open class DevelopmentConfig {

    @Value("\${mcn-source-base-url}")
    val baseUrl: String = "https://ao.portal.ncratleos.com/api/"

    @Value("\${mcn-source-api-key}")
    val apiKey: String = ""

    @Value("\${mcn-source-api-key-service}")
    val service: String = "SLIAM"

    @Bean
    open fun assetService(
        @Autowired assetRepository: AssetRepository,
        @Autowired siteRepository: SiteRepository,
        @Autowired contractRepository: ContractRepository,
        @Autowired assetClassServiceMapRepository: AssetClassServiceMapRepository,
        @Autowired serviceTagUpdatesRepository: ServiceTagUpdatesRepository,
        @Autowired siteNameUpdatesRepository: SiteNameUpdatesRepository
    ): AssetService {
        return StubAssetService(assetRepository, siteRepository, contractRepository, assetClassServiceMapRepository, serviceTagUpdatesRepository, siteNameUpdatesRepository)
    }

    @Bean
    open fun contractService(
        @Autowired contractRepository: ContractRepository,
        @Autowired assetRepository: AssetRepository,
        @Autowired assetService: AssetService
    ): ContractService {
        return StubContractService(contractRepository, assetRepository, assetService)
    }

    @Bean
    open fun macMoveBulkExporter(
        @Autowired entityManager: EntityManager
    ): MacMoveBulkExporter {
        return StubMacMoveBulkExporterImpl(entityManager)
    }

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
        return IbAddEditBulkExporterImpl(serviceTagUpdatesRepository)
    }

    @Bean
    open fun dataResetService(
        @Autowired dateResetRepository: DateResetRepository,
        @Autowired cachingService: CachingService,
        @Value("\${onledger-truncate-tablenames}") onLedgerTruncateTableNames: String
    ): DataResetService {
        return StubDataResetService(dateResetRepository, cachingService,onLedgerTruncateTableNames)
    }

    @Bean
    open fun skippedAssetsExporter(
        @Autowired assetServicesRawRepository: AssetServicesRawRepository
    ): SkippedAssetsExporter {
        return SkippedAssetsExporterImpl(
            assetServicesRawRepository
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

