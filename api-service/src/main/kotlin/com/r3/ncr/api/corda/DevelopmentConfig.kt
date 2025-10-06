package com.r3.ncr.api.corda

import com.r3.ncr.api.repository.*
import com.r3.ncr.api.service.*
import com.r3.ncr.api.service.export.*
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.beans.factory.annotation.Value
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.context.annotation.Profile
import jakarta.persistence.EntityManager
import com.r3.ncr.api.service.support.CachingService
import com.r3.ncr.api.service.support.DataResetService
import com.r3.ncr.api.service.support.StubDataResetService
import org.springframework.web.client.RestClient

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
        @Autowired entityManager: EntityManager
    ): StubMacAddBulkExporterImpl {
        return StubMacAddBulkExporterImpl(entityManager)
    }

    @Bean
    open fun macTerminateBulkExporter(
        @Autowired assetServicesRawRepository: AssetServicesRawRepository
    ): StubMacTerminateBulkExporterImpl {
        return StubMacTerminateBulkExporterImpl(assetServicesRawRepository)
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
    open fun userInfoService(
        @Autowired restClient: RestClient
    ): UserInfoService {
        return UserInfoServiceImpl(restClient)
    }

    @Bean
    open fun cdmAddEditFileCDMAddEditBulkExporter(
        @Autowired siteNameUpdatesRepository: SiteNameUpdatesRepository
    ): CDMAddEditBulkExporterImpl {
        return CDMAddEditBulkExporterImpl(siteNameUpdatesRepository
        )
    }
}

