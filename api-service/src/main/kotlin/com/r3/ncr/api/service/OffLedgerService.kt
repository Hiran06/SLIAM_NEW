package com.r3.ncr.api.service

import com.r3.ncr.api.corda.NodeRPCConnection
import com.r3.ncr.api.dto.*
import com.r3.ncr.api.model.*
import com.r3.ncr.api.repository.AssetRepository
import com.r3.ncr.api.repository.CustomerRepository
import com.r3.ncr.api.repository.ServiceProviderRepository
import com.r3.ncr.api.repository.SiteRepository
import org.slf4j.Logger
import org.slf4j.LoggerFactory


interface OffLedgerService {

    fun validateLocationByGoogleAPI(site: Site): SiteDto?

}

class OffLedgerServiceImpl(
    private val assetRepository: AssetRepository,
    private val customerRepository: CustomerRepository,
    private val serviceProviderRepository: ServiceProviderRepository,
    private val siteRepository: SiteRepository,
    private val connectionWrap: NodeRPCConnection
) : OffLedgerService {

    companion object {
        val logger: Logger = LoggerFactory.getLogger(OffLedgerServiceImpl::class.java)
    }

    override fun validateLocationByGoogleAPI(site: Site): SiteDto? {
        TODO("Not yet implemented")
    }


}