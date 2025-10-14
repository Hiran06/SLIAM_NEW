package com.r3.ncr.api.service.export

import com.r3.ncr.api.repository.AssetServicesRawRepository
import com.r3.ncr.api.utils.CsvUtils
import com.r3.ncr.cordapp.schema.NcrSchemaV1
import com.r3.ncr.cordapp.states.asset.AssetState
import com.r3.ncr.cordapp.states.asset.IBStatus
import net.corda.client.rpc.CordaRPCConnection
import net.corda.core.node.services.vault.PageSpecification
import net.corda.core.node.services.vault.QueryCriteria
import net.corda.core.node.services.vault.Sort
import net.corda.core.node.services.vault.SortAttribute
import org.apache.commons.csv.CSVFormat
import org.apache.commons.csv.CSVPrinter
import org.slf4j.Logger
import org.slf4j.LoggerFactory
import org.springframework.transaction.annotation.Transactional
import java.io.File
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

abstract class MacTerminateBulkExporter : BaseBulkExporter() {
    protected val macTerminateHeaderArray = arrayOf(
        "Row # * ",
        "Transaction Type *",
        "Country Code *",
        "Terminate Level *",
        "Customer Number *",
        "Contract Number *",
        "Modifier Number *",
        "Suspend Credits",
        "Service Line Number",
        "Service Name",
        "Site Number",
        "Subline Number",
        "Covered Site?",
        "Product ID",
        "Serial Number",
        "Item Instance Number",
        "Termination Date *",
        "Termination Reason *",
        "Termination Authorization *"
    )
}
open class MacTerminateBulkExporterImpl(
    private val assetServicesRawRepository: AssetServicesRawRepository,
    private val ncrRpcConnection: CordaRPCConnection
) : MacTerminateBulkExporter() {

    private val logger: Logger = LoggerFactory.getLogger(this::class.java)
    @Transactional
    override fun processExportFile(baseFileLocation: String, fileIdentifier: String): File {
        logger.info("Processing MacTerminateBulkExport")
        val startTimeStamp = System.currentTimeMillis()
        val dateFormatter = DateTimeFormatter.ofPattern("dd-MMM-yyyy")
        val startDate = LocalDate.now().format(dateFormatter)
        val macTerminateBulkFile = File(baseFileLocation, "MAC-Terminate-$fileIdentifier.csv")
        macTerminateBulkFile.createNewFile()
        var recordCounter = 0
        macTerminateBulkFile.bufferedWriter().use { outBufferedWriter ->
            CSVPrinter(outBufferedWriter, CSVFormat.Builder.create().build()).use { csvPrinter ->
                csvPrinter.printRecord((1..macTerminateHeaderArray.size).toList())
                csvPrinter.printRecord("Terminate", "Date", LocalDateTime.now())
                csvPrinter.printRecord(*macTerminateHeaderArray)
                val assetsWithDuplicateServices = assetServicesRawRepository.findAssetItemInstancesWithDuplicateServices()

                var pageNumber = 1
                val pageSize = 100
                do {
                    val pageSpec = PageSpecification(pageNumber = pageNumber, pageSize = pageSize)

                    val pageResult = ncrRpcConnection.proxy.vaultQueryBy(
                        criteria = QueryCriteria.VaultQueryCriteria(),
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
                    pageResult.states.filter { !assetsWithDuplicateServices.contains(it.state.data.itemInstanceNbr) && it.state.data.ibStatus != IBStatus.D }
                        .forEach { stateRef ->
                        val removedServices = stateRef.state.data.removedServices.toMutableSet();
                        if (removedServices.isNotEmpty()) {
                            val assetState = stateRef.state.data
                            removedServices.forEach {serviceNbr ->
                                ++recordCounter
                                val assetServicesRawData = assetServicesRawRepository.findByItemInstanceAndServiceNbr(
                                    assetState.itemInstanceNbr,
                                    serviceNbr
                                )?.firstOrNull()
                                csvPrinter.printRecord(
                                    *arrayOf(
                                        recordCounter, //Record Number
                                        "T", //Transaction Type
                                        CsvUtils.escapeAndSanitizeCsvField(assetServicesRawData?.country ?: ""),// Country Code
                                        "S",// Terminate Level
                                        CsvUtils.escapeAndSanitizeCsvField(assetServicesRawData?.customerNbr ?: ""), // Customer Number
                                        CsvUtils.escapeAndSanitizeCsvField(assetServicesRawData?.contractNbr ?: ""), // Contract Number
                                        CsvUtils.escapeAndSanitizeCsvField(assetServicesRawData?.contractModifier ?: ""), // Modifier Number
                                        "", // Suspend Credits
                                        CsvUtils.escapeAndSanitizeCsvField(assetServicesRawData?.serviceLineNbr ?: ""), // Service Line Number
                                        CsvUtils.escapeAndSanitizeCsvField(assetServicesRawData?.serviceNbr ?: ""), // Service Name
                                        if(assetState.autoMoved) CsvUtils.escapeAndSanitizeCsvField(assetState.previousSiteNbr) else CsvUtils.escapeAndSanitizeCsvField(assetState.siteId ?: ""), // Site Number
                                        CsvUtils.escapeAndSanitizeCsvField(assetServicesRawData?.sublineNbr ?: ""), // Subline Number
                                        "N", // Covered Site
                                        CsvUtils.escapeAndSanitizeCsvField(assetServicesRawData?.productId ?: ""), // Product ID
                                        CsvUtils.escapeAndSanitizeCsvField(assetServicesRawData?.serialNbr ?: ""), // Serial Number
                                        CsvUtils.escapeAndSanitizeCsvField(assetState.itemInstanceNbr), // Item Instance Number
                                        CsvUtils.escapeAndSanitizeCsvField(startDate), // Termination Date
                                        "109", // Termination Reason
                                        "" // Termination Authorization
                                    )
                                )
                                if (recordCounter % 50 == 0) {
                                    csvPrinter.flush()
                                }
                            }
                        }
                    }
                    pageNumber++
                } while ((pageSpec.pageSize * (pageNumber - 1)) <= (pageResult.totalStatesAvailable))

                csvPrinter.flush()
            }
        }
        logger.info("MAC Termination file processing stats[Total time(ms), recordCounter]: [" + (System.currentTimeMillis() - startTimeStamp)+", $recordCounter]")
        return macTerminateBulkFile
    }
}

open class StubMacTerminateBulkExporterImpl(
    private val assetServicesRawRepository: AssetServicesRawRepository
) : MacTerminateBulkExporter() {
    @Transactional
    override fun processExportFile(baseFileLocation: String, fileIdentifier: String): File {
        val macTerminateBulkFile = File(baseFileLocation, "MAC-Terminate-$fileIdentifier.csv")
        macTerminateBulkFile.createNewFile()
        return macTerminateBulkFile
    }
}