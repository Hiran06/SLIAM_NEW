package com.r3.ncr.api.service.support

import com.r3.ncr.api.repository.DateResetRepository
import com.r3.ncr.api.service.import.AssetClassServiceMapBulkImporter
import com.r3.ncr.api.service.import.BaseBulkImporter
import com.r3.ncr.api.service.import.ServiceTypeBulkImporter
import com.r3.ncr.cordapp.flows.StatusCode
import com.r3.ncr.cordapp.flows.query.DataResetFlows
import net.corda.client.rpc.CordaRPCConnection
import net.corda.core.messaging.FlowHandle
import net.corda.core.utilities.getOrThrow
import org.slf4j.Logger
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Value
import org.springframework.transaction.annotation.Transactional

interface DataResetService {
    fun dataReset()
    fun setActiveImporter(importer: BaseBulkImporter)
}

open class DataResetServiceImpl(
    private val dateResetRepository: DateResetRepository,
    private val ncrRpcConnection: CordaRPCConnection,
    private val customerRpcConnection: CordaRPCConnection,
    private val cachingService: CachingService,
    @Value("\${onledger-truncate-tablenames}") private val onLedgerTruncateTableNames: String

) : DataResetService {

    companion object {
        val logger: Logger = LoggerFactory.getLogger(DataResetServiceImpl::class.java)
    }
    private var activeImporter :BaseBulkImporter? = null

    private fun getNodeRpcConnection(isCustomerInitiated: Boolean = false): CordaRPCConnection {
        return if (isCustomerInitiated) {
            customerRpcConnection
        } else {
            ncrRpcConnection
        }
    }

    /*
    * Steps
    * 1. Truncate the offledger tables
    * 2. Truncate onLedger (ncr,client) tables
    * 3. Purge Caches
    * Note - Exclude Notary DB purge since states already removed from client nodes
    * Hence double spend scenario won't occur*/
    @Transactional
    override fun dataReset() {
        // Step 0 : Terminate Active Import
        activeImporter?.terminateImport()
        //Step 1
        var truncateTableNames = fetchTruncateTableNames()
        logger.info("List of Tables to Truncate :$truncateTableNames")
        if (!truncateTableNames.isNullOrEmpty()) {
            dateResetRepository.truncateTables(truncateTableNames)
        } else {
            logger.info("No Tables found to truncate")
        }
        //Step 2
        val onLedgerTruncateStatus = truncateOnLedgerTables()
        logger.info("onLedgerTruncateStatus =>$onLedgerTruncateStatus")

        //Step 3
        cachingService.purgeAllCache()
    }

    override fun setActiveImporter(importer: BaseBulkImporter) {
        activeImporter = importer
    }

    private fun fetchTruncateTableNames(): String {
        logger.info("Fetch Tables Names to truncate...")
        return dateResetRepository.fetchTruncateTableNames()
    }


    private fun truncateOnLedgerTables(): String {
        logger.info("Begin truncating NCR node onLedger Tables...")
        val nodeRpcConnection = getNodeRpcConnection()
        val customerRpcConnection = getNodeRpcConnection(true)
        val flowHandleNCRNode: FlowHandle<StatusCode> =
            nodeRpcConnection.proxy.startFlowDynamic(DataResetFlows.ResetOnLedgerData::class.java,
                onLedgerTruncateTableNames)
        val flowResultNCR = flowHandleNCRNode.returnValue.getOrThrow()
        logger.info("Begin truncating Client node onLedger Tables...")
        val flowHandleClientNode: FlowHandle<StatusCode> =
            customerRpcConnection.proxy.startFlowDynamic(DataResetFlows.ResetOnLedgerData::class.java,
                onLedgerTruncateTableNames)
        val flowResultClient = flowHandleClientNode.returnValue.getOrThrow()
        return if (flowResultNCR.code == StatusCode.SUCCESS.code && flowResultClient.code == StatusCode.SUCCESS.code) {
            "Successfully Reset OnLedger Data"
        } else {
            "OnLedger Data Reset Failed"
        }

    }
}
open class StubDataResetService(
    private val dateResetRepository: DateResetRepository,
    private val cachingService: CachingService,
    @Value("\${onledger-truncate-tablenames}") private val onLedgerTruncateTableNames: String
) : DataResetService {

    companion object {
        val logger: Logger = LoggerFactory.getLogger(DataResetServiceImpl::class.java)
    }

    private var activeImporter :BaseBulkImporter? = null

    @Transactional
    override fun dataReset() {
        // Step 0 : Terminate Active Import
        activeImporter?.terminateImport()
        //Step 1
        var truncateTableNames = fetchTruncateTableNames()
        DataResetServiceImpl.logger.info("List of Tables to Truncate :$truncateTableNames")
        if (!truncateTableNames.isNullOrEmpty()) {
            dateResetRepository.truncateTables(truncateTableNames)
        } else {
            DataResetServiceImpl.logger.info("No Tables found to truncate")
        }
        //Step 2
        cachingService.purgeAllCache()
    }

    override fun setActiveImporter(importer: BaseBulkImporter) {
        activeImporter = importer
    }

    private fun fetchTruncateTableNames(): String {
        DataResetServiceImpl.logger.info("Fetch Tables Names to truncate...")
        return dateResetRepository.fetchTruncateTableNames()
    }
}