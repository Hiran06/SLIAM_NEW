package com.r3.ncr.api.config

import org.slf4j.Logger
import org.slf4j.LoggerFactory
import org.springframework.boot.context.properties.ConfigurationProperties
import org.springframework.stereotype.Component
import javax.annotation.PostConstruct

@Component
@ConfigurationProperties(prefix = "azure")
open class AzureADConfig {
    lateinit var tenantIds: String
    lateinit var clientIds: String
    lateinit var b2cDomain: String
    lateinit var b2cClientId: String
    lateinit var b2cTenantName: String
    lateinit var b2cPolicy: String
    lateinit var b2cClientSecret: String

    val clientIdList: List<String>
        get() = clientIds.split(",").map { it.trim() }

    private val logger: Logger = LoggerFactory.getLogger(AzureADConfig::class.java)
    @PostConstruct
    fun logLoadedProperties() {
        logger.debug(">>> Loaded AzureAdTenantIds: $tenantIds")
        logger.debug(">>> Loaded azureAdClientIds: $clientIds")
        logger.debug(">>> Loaded b2cDomain: $b2cDomain")
        logger.debug(">>> Loaded b2cClientId: $b2cClientId")
        logger.debug(">>> Loaded b2cTenantName: $b2cTenantName")
        logger.debug(">>> Loaded b2cPolicy: $b2cPolicy")
        logger.debug(">>> Loaded b2cClientSecret: $b2cClientSecret")
        logger.debug(">>> Constructed clientIdList: $clientIdList")
    }
}