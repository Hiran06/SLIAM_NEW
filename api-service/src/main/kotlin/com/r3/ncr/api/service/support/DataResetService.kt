package com.r3.ncr.api.service.support

import com.r3.ncr.api.repository.DateResetRepository
import com.r3.ncr.api.service.AssetAuditService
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
    private val assetAuditService: AssetAuditService,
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
        assetAuditService.terminateAutomation();
        //Step 1
        var truncateTableNames = fetchTruncateTableNames()
        logger.debug("List of Tables to Truncate :$truncateTableNames")
        //Fix for SQL injection
        val validatedTables = validateTruncateTableNames(truncateTableNames)

        if (validatedTables.isNotEmpty()) {
            dateResetRepository.truncateTables(validatedTables.joinToString(","))
        } else {
            logger.info("No Tables found to truncate")
        }
        //Step 2
        val onLedgerTruncateStatus = truncateOnLedgerTables()
        logger.debug("onLedgerTruncateStatus =>$onLedgerTruncateStatus")

        //Step 3
        cachingService.purgeAllCache()
    }

    override fun setActiveImporter(importer: BaseBulkImporter) {
        activeImporter = importer
    }

    private fun fetchTruncateTableNames(): String {
        logger.debug("Fetch Tables Names to truncate...")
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

    /**
     * Fix for SQL injection
     * NCR context this SQL injection is invalid since expectation is truncate
     * all tables in DB schema.
     * However check against whitelist table names added to remove issue from coverity scan
     * @param tableNames
     * @return
     */
    private fun validateTruncateTableNames(tableNames: String): List<String> {
        val truncateTableNames = fetchTruncateTableNames()
        val allowedTables: Set<String> = truncateTableNames
            .split(",")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .toSet()

        val requestedTables = tableNames.split(",").map { it.trim() }

        val invalidTables = requestedTables.filter { it !in allowedTables }
        if (invalidTables.isNotEmpty()) {
            logger.warn("Invalid table names requested for truncate: $invalidTables")
        }

        return requestedTables.filter { it in allowedTables }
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

        val validatedTables = validateTruncateTableNames(truncateTableNames)

        if (validatedTables.isNotEmpty()) {
            dateResetRepository.truncateTables(validatedTables.joinToString(","))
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

    private fun validateTruncateTableNames(tableNames: String): List<String> {
        val truncateTableNames = fetchTruncateTableNames()
        val allowedTables: Set<String> = truncateTableNames
            .split(",")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .toSet()
        val requestedTables = tableNames.split(",").map { it.trim() }

        val invalidTables = requestedTables.filter { it !in allowedTables }
        if (invalidTables.isNotEmpty()) {
            logger.warn("Invalid table names requested for truncate: $invalidTables")
        }

        return requestedTables.filter { it in allowedTables }
    }
}