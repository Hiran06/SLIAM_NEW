package com.r3.ncr.api.service.export

import com.r3.ncr.api.enums.FileType
import com.r3.ncr.api.model.Asset
import com.r3.ncr.api.model.enum.AccountSiteStatus
import com.r3.ncr.api.service.FileUploadLogService
import com.r3.ncr.api.service.support.CachingService
import com.r3.ncr.api.utils.CsvUtils
import com.r3.ncr.cordapp.schema.NcrSchemaV1
import com.r3.ncr.cordapp.states.asset.AssetState
import com.r3.ncr.cordapp.states.asset.IBStatus
import jakarta.persistence.EntityManager
import net.corda.client.rpc.CordaRPCConnection
import net.corda.core.node.services.vault.Builder.equal
import net.corda.core.node.services.vault.PageSpecification
import net.corda.core.node.services.vault.QueryCriteria.VaultCustomQueryCriteria
import net.corda.core.node.services.vault.Sort
import net.corda.core.node.services.vault.SortAttribute
import net.corda.core.node.services.vault.builder
import org.apache.commons.csv.CSVFormat
import org.apache.commons.csv.CSVPrinter
import org.slf4j.Logger
import org.slf4j.LoggerFactory
import org.springframework.transaction.annotation.Transactional
import java.io.File
import java.time.LocalDateTime

abstract class MacMoveBulkExporter : BaseBulkExporter() {

    protected val macMoveHeaderArray = arrayOf(
        "Row #",
        "Transaction Type",
        "Country Code",
        "Current Customer Number *",
        "Current Site Number *",
        "New Customer Number",
        "New Site Number *",
        "Move All Products at Site? *",
        "Product ID",
        "Serial Number",
        "Item Instance Number",
        "Service Tag",
        "Move Effective Date",
        "Cancel Future Move? *",
        "Results",
        "Transaction Status",
        "Inactive Site"
    )

}

open class MacMoveBulkExporterImpl(
    private val ncrRpcConnection: CordaRPCConnection,
    private val cachingService: CachingService,
    private val fileUploadLogService: FileUploadLogService
) : MacMoveBulkExporter() {

    private val logger: Logger = LoggerFactory.getLogger(this::class.java)

    override fun processExportFile(baseFileLocation: String, fileIdentifier: String, mcns: List<String>, startTs: Long, fileType: FileType): File {
        logger.info("Processing MacMoveBulkExport")
        val startTimeStamp = System.currentTimeMillis()
        val macMoveBulkFile = File(baseFileLocation, "MAC-Move-$fileIdentifier.csv")
        macMoveBulkFile.createNewFile()
        var recordCounter = 0
        macMoveBulkFile.bufferedWriter().use { outBufferedWriter ->
            CSVPrinter(outBufferedWriter, CSVFormat.Builder.create().build()).use { csvPrinter ->
                csvPrinter.printRecord((1..macMoveHeaderArray.size).toList())
                csvPrinter.printRecord("Move", "Date", LocalDateTime.now())
                csvPrinter.printRecord(*macMoveHeaderArray)

                var pageNumber = 1
                val pageSize = 2000
                do {

                    val pageSpec = PageSpecification(pageNumber = pageNumber, pageSize = pageSize)
                    val pageResult = ncrRpcConnection.proxy.vaultQueryBy(
                        criteria = VaultCustomQueryCriteria(
                            builder { NcrSchemaV1.PersistentAsset::customerId.`in`(mcns) }
                        ).and(
                            VaultCustomQueryCriteria(
                                NcrSchemaV1.PersistentAsset::autoMoved.equal(true)
                            )
                        ),
                        paging = pageSpec,
                        contractStateType = AssetState::class.java,
                        sorting = Sort(
                            listOf(
                                Sort.SortColumn(
                                    sortAttribute = SortAttribute.Custom(
                                        NcrSchemaV1.PersistentAsset::class.java,
                                        NcrSchemaV1.PersistentAsset::contracts.name
                                    ), direction = Sort.Direction.ASC
                                )
                            )
                        )
                    )
                    pageResult.states?.filter { it.state.data.ibStatus != IBStatus.D }?.forEach { stateRef ->
                        val assetState = stateRef.state.data
                        ++recordCounter
                        csvPrinter.printRecord(
                            *arrayOf(
                                recordCounter, //Record Number
                                "M", //Transaction Type
                                "",// Country Code
                                CsvUtils.escapeAndSanitizeCsvField(assetState.previousCustomerNbr), //Old/Previous Customer Nbr
                                CsvUtils.escapeAndSanitizeCsvField(assetState.previousSiteNbr), //Old Site Nbr
                                CsvUtils.escapeAndSanitizeCsvField(assetState.customerId ?: ""), //New Customer Nbr
                                CsvUtils.escapeAndSanitizeCsvField(assetState.siteId ?: ""), //New Site Nbr
                                "N",  //Move All Products at Site? * Default N
                                CsvUtils.escapeAndSanitizeCsvField(assetState.productId), //Product Id
                                CsvUtils.escapeAndSanitizeCsvField(assetState.serialNbr), //Serial Nbr
                                CsvUtils.escapeAndSanitizeCsvField(assetState.itemInstanceNbr), //Item Instance Number (000000)
                                "", //Service Tag
                                "", // Move Effective Date,
                                "", // Cancel Future Move? *
                                "", // Results
                                "",  // Transaction Status
                                if(isInactiveSite(assetState)) "Y" else "N"
                            )
                        )
                        if (recordCounter % 50 == 0) {
                            csvPrinter.flush()
                        }
                    }
                    pageNumber++
                    if(recordCounter % 2000 == 0) {
                        fileUploadLogService.updateExecutionTime(fileIdentifier, startTs)
                    }
                } while (((pageSpec.pageSize.toLong()) * (pageNumber - 1)) <= (pageResult.totalStatesAvailable))

                csvPrinter.flush()
            }
        }
        logger.info("MAC Move file processing stats[Total time(ms), recordCounter]: [" + (System.currentTimeMillis() - startTimeStamp) + ", $recordCounter]")
        return macMoveBulkFile
    }

    private fun isInactiveSite(assetState: AssetState): Boolean {
        if(assetState.customerId.isNullOrBlank()) return  false

        val site = cachingService.getCustomerSiteCache(assetState.customerId!!)?.find {
            it.siteNbr == assetState.siteId
        }
        return  site == null || site.siteStatusCode == AccountSiteStatus.I
    }

}

open class StubMacMoveBulkExporterImpl(
    private val entityManager: EntityManager
) : MacMoveBulkExporter() {

    private val logger: Logger = LoggerFactory.getLogger(this::class.java)

    @Transactional
    override fun processExportFile(baseFileLocation: String, fileIdentifier: String, mcns: List<String>, startTs: Long, fileType: FileType): File {
        logger.info("Processing MacMoveBulkExport")
        val startTimeStamp = System.currentTimeMillis()
        val macMoveBulkFile = File(baseFileLocation, "MAC-Move-$fileIdentifier.csv")
        macMoveBulkFile.createNewFile()
        var recordCounter = 0
        macMoveBulkFile.bufferedWriter().use { outBufferedWriter ->
            CSVPrinter(outBufferedWriter, CSVFormat.Builder.create().build()).use { csvPrinter ->
                csvPrinter.printRecord((1..macMoveHeaderArray.size).toList())
                csvPrinter.printRecord("Move", "Date", LocalDateTime.now())
                csvPrinter.printRecord(*macMoveHeaderArray)

                val q = entityManager.createQuery("from Asset a where a.autoMoved = true ")
                scrollableResults(q).use { results ->
                    while (results.next()) {
                        val asset = results.get() as Asset
                        ++recordCounter
                        csvPrinter.printRecord(
                            *arrayOf(
                                recordCounter, //Record Number
                                "M", //Transaction Type
                                "",// Country Code
                                CsvUtils.escapeAndSanitizeCsvField(asset.previousCustomerNbr), //Old/Previous Customer Nbr
                                CsvUtils.escapeAndSanitizeCsvField(asset.previousSiteNbr), //Old Site Nbr
                                CsvUtils.escapeAndSanitizeCsvField(asset.customer?.customerNbr ?: ""), //New Customer Nbr
                                CsvUtils.escapeAndSanitizeCsvField(asset.site?.ncrSiteId ?: ""), //New Site Nbr
                                "N",  //Move All Products at Site? * Default N
                                CsvUtils.escapeAndSanitizeCsvField(asset.productId), //Product Id
                                CsvUtils.escapeAndSanitizeCsvField(asset.serialNbr), //Serial Nbr
                                CsvUtils.escapeAndSanitizeCsvField(asset.itemInstance), //Item Instance Number (000000)
                                CsvUtils.escapeAndSanitizeCsvField(asset.serviceTag), //Service Tag
                                "", // Move Effective Date,
                                "", // Cancel Future Move? *
                                "", // Results
                                ""  // Transaction Status
                            )
                        )
                        if (results.rowNumber % 50 == 0) {
                            csvPrinter.flush()
                        }
                    }
                }
            }
        }
        logger.info("MAC Move file processing stats[Total time(ms), recordCounter]: [" + (System.currentTimeMillis() - startTimeStamp) + ", $recordCounter]")
        return macMoveBulkFile
    }

}