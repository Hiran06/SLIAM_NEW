package com.r3.ncr.api.service.export

import com.r3.ncr.api.model.Asset
import com.r3.ncr.cordapp.flows.FlowResult
import com.r3.ncr.cordapp.flows.StatusCode
import com.r3.ncr.cordapp.flows.query.AssetQueryFlows
import com.r3.ncr.cordapp.states.asset.AssetState
import net.corda.client.rpc.CordaRPCConnection
import net.corda.core.messaging.FlowHandle
import net.corda.core.node.services.Vault
import net.corda.core.node.services.vault.PageSpecification
import net.corda.core.utilities.getOrThrow
import org.apache.commons.csv.CSVFormat
import org.apache.commons.csv.CSVPrinter
import org.slf4j.Logger
import org.slf4j.LoggerFactory
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.transaction.annotation.Transactional
import java.io.File
import java.time.LocalDateTime
import jakarta.persistence.EntityManager

abstract class IbAddEditBulkExporter : BaseBulkExporter() {

    protected val ibAddEditHeaderArray = arrayOf(
        "Product ID*(0000-0000-0000)",
        "Serial Number (Max 20 Characters)",
        "Item Instance Number(000000)",
        "Current Customer Number(00000XX)",
        "New Customer Number(00000XX)",
        "Current Site Number(00000000XX)",
        "New Site Number(00000000XX)",
        "Installed Date(dd-mmm-yyyy)",
        "External Reference",
        "Service Tag",
        "Country Code*(XX)",
        "WOT Quote Number",
        "Project Site ID",
        "SPOT ID",
        "Security Risk",
        "Service Tier",
        "Software Key",
        "Software Key Effective Date(dd-mmm-yyyy)",
        "Software Key Expiration Date(dd-mmm-yyyy)",
        "Entitlement Expiration Date(dd-mmm-yyyy)",
        "RQS ID",
        "Media Type",
        "License Model",
        "License Start Date",
        "License End Date",
        "CIT Vendor",
        "MDM Product Identifier",
        "MDM Solution Identifier",
        "Package Identifier",
        "Subpackage Identifier",
        "Ignore SN Warning",
        "Results"
    )

}

open class IbAddEditBulkExporterImpl(
    private val ncrRpcConnection: CordaRPCConnection
) : IbAddEditBulkExporter() {

    private val logger: Logger = LoggerFactory.getLogger(this::class.java)

    @Transactional
    override fun processExportFile(baseFileLocation: String, fileIdentifier: String): File {
        logger.info("Processing IbAddEditBulkExport")
        val startTimeStamp = System.currentTimeMillis()
        val ibAddEditFile = File(baseFileLocation, "IB-Add-Edit-$fileIdentifier.csv")
        ibAddEditFile.createNewFile()
        var recordCounter = 0
        ibAddEditFile.bufferedWriter().use { outBufferedWriter ->
            CSVPrinter(outBufferedWriter, CSVFormat.Builder.create().build()).use { csvPrinter ->
                csvPrinter.printRecord((1..ibAddEditHeaderArray.size).toList())
                csvPrinter.printRecord("Install Base Equipment Script", "Date", LocalDateTime.now())
                csvPrinter.printRecord(*ibAddEditHeaderArray)

                var pageNumber = 1
                val pageSize = 100
                do {
                    val pageSpec = PageSpecification(pageNumber = pageNumber, pageSize = pageSize)

                    val flow: FlowHandle<FlowResult<Vault.Page<AssetState>>> = ncrRpcConnection.proxy.startFlowDynamic(
                        AssetQueryFlows.ListAutoModifiedAssets::class.java, pageSpec
                    )
                    val flowResult = flow.returnValue.getOrThrow()
                    if (flowResult.code == StatusCode.SUCCESS.code) {
                        flowResult.result?.states?.forEach { stateRef ->
                            val assetState = stateRef.state.data
                            ++recordCounter
                            csvPrinter.printRecord(
                                *arrayOf(
                                    assetState.productId, //Sub-Line Name
                                    assetState.serialNbr, //Sub-Line Serial Number
                                    assetState.itemInstanceNbr, //Item Instance Number (000000)
                                    assetState.previousCustomerNbr ?: assetState.customerId
                                    ?: "", //Current Customer Number (00000XX)
                                    assetState.customerId ?: "", //New Customer Nbr
                                    assetState.previousSiteNbr ?: assetState.siteId ?: "", //Current Site Number(00000000XX)
                                    assetState.siteId ?: "", //New Site Nbr
                                    "", //Installed Date(dd-mmm-yyyy)
                                    "",  //External Reference
                                    "", //Service Tag
                                    "",  //Country Code
                                    "", //WOT Quote Number
                                    "", //Project Site ID
                                    "", //SPOT ID
                                    "", //Security Risk
                                    "", //Service Tier
                                    assetState.softwareKeyId,  //Software Key
                                    "", //Software Key Effective Date (dd-mmm-yyyy)
                                    "", //Software Key Expiration Date (dd-mmm-yyyy)
                                    "", //Entitlement Expiration Date (dd-mmm-yyyy)
                                    "", //RQS ID
                                    "", //Media Type
                                    "", //License Model
                                    "", //License Start Date
                                    "", //License End Date
                                    "", //CIT Vendor
                                    "", //MDM Product Identifier
                                    "", //MDM Solution Identifier
                                    "", //Package Identifier
                                    "", //Subpackage Identifier
                                    "", //Ignore SN Warning
                                    ""  //Results
                                )
                            )
                            if (recordCounter % 50 == 0) {
                                csvPrinter.flush()
                            }
                        }
                    } else {
                        throw DataIntegrityViolationException(
                            "Reason: Code- " + flowResult.code + " Message- " + flowResult.msg, flowResult.e!!
                        )
                    }
                    pageNumber++
                } while (((pageSpec.pageSize.toLong()) * (pageNumber - 1)) <= (flowResult.result?.totalStatesAvailable ?: 0L))
                csvPrinter.flush()
            }
        }
        logger.info("IB-Add-Edit-Bulk-Export file processing stats[Total time(ms), recordCounter]: [" + (System.currentTimeMillis() - startTimeStamp) + ", $recordCounter]")
        return ibAddEditFile
    }

}

open class StubIbAddEditBulkExporter(
    private val entityManager: EntityManager
) : IbAddEditBulkExporter() {

    private val logger: Logger = LoggerFactory.getLogger(this::class.java)

    @Transactional
    override fun processExportFile(baseFileLocation: String, fileIdentifier: String): File {
        logger.info("Processing IbAddEditBulkExport")
        val startTimeStamp = System.currentTimeMillis()
        val ibAddEditFile = File(baseFileLocation, "IB-Add-Edit-$fileIdentifier.csv")
        ibAddEditFile.createNewFile()
        var recordCounter = 0
        ibAddEditFile.bufferedWriter().use { outBufferedWriter ->
            CSVPrinter(outBufferedWriter, CSVFormat.Builder.create().build()).use { csvPrinter ->
                csvPrinter.printRecord((1..ibAddEditHeaderArray.size).toList())
                csvPrinter.printRecord("Install Base Equipment Script", "Date", LocalDateTime.now())
                csvPrinter.printRecord(*ibAddEditHeaderArray)

                val q = entityManager.createQuery("from Asset")
                scrollableResults(q).use { results ->
                    while (results.next()) {
                        val asset = results.get(0) as Asset
                        ++recordCounter
                        csvPrinter.printRecord(
                            *arrayOf(
                                asset.productId, //Sub-Line Name
                                asset.serialNbr, //Sub-Line Serial Number
                                asset.itemInstance, //Item Instance Number (000000)
                                asset.previousCustomerNbr
                                    ?: asset.customer?.customerNbr, //Current Customer Number (00000XX)
                                asset.customer?.customerNbr ?: "", //New Customer Nbr
                                asset.previousSiteNbr ?: asset.site?.ncrSiteId, //Current Site Number(00000000XX)
                                asset.site?.ncrSiteId ?: "", //New Site Nbr
                                asset.installedTs, //Installed Date(dd-mmm-yyyy)
                                asset.externalRefNbr,  //External Reference
                                asset.serviceTag, //Service Tag
                                asset.customer?.hqCountry,  //Country Code
                                "", //WOT Quote Number
                                "", //Project Site ID
                                "", //SPOT ID
                                "", //Security Risk
                                "", //Service Tier
                                asset.softwareKeyId,  //Software Key
                                "", //Software Key Effective Date (dd-mmm-yyyy)
                                "", //Software Key Expiration Date (dd-mmm-yyyy)
                                "", //Entitlement Expiration Date (dd-mmm-yyyy)
                                "", //RQS ID
                                "", //Media Type
                                "", //License Model
                                "", //License Start Date
                                "", //License End Date
                                "", //CIT Vendor
                                "", //MDM Product Identifier
                                "", //MDM Solution Identifier
                                "", //Package Identifier
                                "", //Subpackage Identifier
                                "", //Ignore SN Warning
                                ""  //Results
                            )
                        )
                        if (results.rowNumber % 50 == 0) {
                            csvPrinter.flush()
                        }
                    }
                }
            }
        }
        logger.info("IB-Add-Edit-Bulk-Export file processing stats[Total time(ms), recordCounter]: [" + (System.currentTimeMillis() - startTimeStamp) + ", $recordCounter]")
        return ibAddEditFile
    }

}