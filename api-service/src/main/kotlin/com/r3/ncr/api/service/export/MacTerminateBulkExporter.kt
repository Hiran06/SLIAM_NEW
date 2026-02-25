package com.r3.ncr.api.service.export

import com.r3.ncr.api.enums.FileType
import com.r3.ncr.api.repository.AssetServicesRawRepository
import com.r3.ncr.api.service.FileUploadLogService
import com.r3.ncr.api.utils.CsvUtils
import com.r3.ncr.cordapp.schema.NcrSchemaV1
import com.r3.ncr.cordapp.states.asset.AssetState
import com.r3.ncr.cordapp.states.asset.IBStatus
import net.corda.client.rpc.CordaRPCConnection
import net.corda.core.node.services.vault.*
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
    private val ncrRpcConnection: CordaRPCConnection,
    private val fileUploadLogService: FileUploadLogService
) : MacTerminateBulkExporter() {

    private val logger: Logger = LoggerFactory.getLogger(this::class.java)
    @Transactional
    override fun processExportFile(baseFileLocation: String, fileIdentifier: String, mcns: List<String>, startTs: Long, fileType: FileType): File {
        logger.info("Processing MacTerminateBulkExport")
        val startTimeStamp = System.currentTimeMillis()
        val dateFormatter = DateTimeFormatter.ofPattern("dd-MMM-yyyy")
        val startDate = LocalDate.now().format(dateFormatter)
        val macTerminateBulkFile = File(baseFileLocation, "MAC-Terminate-$fileIdentifier.csv")
        macTerminateBulkFile.createNewFile()

        /** Preload Data **/
        logger.info("Preloading Initial Data")
        val assetsWithDuplicateServices = assetServicesRawRepository.findAssetItemInstancesWithDuplicateServices()
        logger.info("Preloading Initial Data Complete. Time Taken(ms): ${System.currentTimeMillis() - startTimeStamp}")


        var recordCounter = 0
        var count = 1
        macTerminateBulkFile.bufferedWriter().use { outBufferedWriter ->
            CSVPrinter(outBufferedWriter, CSVFormat.Builder.create().build()).use { csvPrinter ->
                csvPrinter.printRecord((1..macTerminateHeaderArray.size).toList())
                csvPrinter.printRecord("Terminate", "Date", LocalDateTime.now())
                csvPrinter.printRecord(*macTerminateHeaderArray)

                val itemInstances = mutableSetOf<String>()
                val headers = macTerminateHeaderArray.toList()
                val totalCols = headers.size
                var pageNumber = 1
                val pageSize = 2000
                do {
                    logger.info("Fetching Assets from Ledger")
                    val fetchAssetTS = System.currentTimeMillis()
                    val pageSpec = PageSpecification(pageNumber = pageNumber, pageSize = pageSize)
                    val pageResult = ncrRpcConnection.proxy.vaultQueryBy(
                        criteria = QueryCriteria.VaultCustomQueryCriteria(
                            builder { NcrSchemaV1.PersistentAsset::customerId.`in`(mcns) }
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
                    logger.info("Fetching Assets Complete. Time Taken(ms): ${System.currentTimeMillis() - fetchAssetTS}")

                    logger.info("Preloading Data")
                    val preloadStartTimeStamp = System.currentTimeMillis()
                    itemInstances.clear()
                    pageResult.states
                        .filter { !assetsWithDuplicateServices.contains(it.state.data.itemInstanceNbr) && it.state.data.ibStatus != IBStatus.D }
                        .forEach { stateRef ->
                            val state = stateRef.state.data
                            itemInstances.add(state.itemInstanceNbr)
                        }

                    val allActiveServices = assetServicesRawRepository.findByItemInstances(itemInstances)?: emptyList()
                    val rawServicesByItemInstance = allActiveServices.groupBy { it.itemInstance }
                    logger.info("Preloading Data Complete. Time Taken(ms): ${System.currentTimeMillis() - preloadStartTimeStamp}")

                    pageResult.states
                        .filter { !assetsWithDuplicateServices.contains(it.state.data.itemInstanceNbr) && it.state.data.ibStatus != IBStatus.D }
                        .forEach { stateRef ->
                            val removedServices = stateRef.state.data.removedServices.toMutableSet();
                            if (removedServices.isNotEmpty()) {
                                val assetState = stateRef.state.data
                                removedServices.forEach {serviceNbr ->
                                    ++recordCounter
                                    val assetServicesRawData = rawServicesByItemInstance[assetState.itemInstanceNbr]?.firstOrNull { it.serviceNbr == serviceNbr }

                                    val row = MutableList(totalCols) { "" }
                                    var idx = 0

                                    row[idx++] = recordCounter.toString() // Row #
                                    row[idx++] = "T"
                                    row[idx++] = CsvUtils.escapeAndSanitizeCsvField(assetServicesRawData?.country ?: "") // Country Code
                                    row[idx++] =  "S"// Terminate Level
                                    row[idx++] = CsvUtils.escapeAndSanitizeCsvField(assetServicesRawData?.customerNbr ?: "") // Customer Number
                                    row[idx++] = CsvUtils.escapeAndSanitizeCsvField(assetServicesRawData?.contractNbr ?: "") // Contract Number
                                    row[idx++] = CsvUtils.escapeAndSanitizeCsvField(assetServicesRawData?.contractModifier ?: "") // Modifier Number
                                    row[idx++] = "" // Suspend Credits
                                    row[idx++] = CsvUtils.escapeAndSanitizeCsvField(assetServicesRawData?.serviceLineNbr ?: "") // Service Line Number
                                    row[idx++] = CsvUtils.escapeAndSanitizeCsvField(assetServicesRawData?.serviceNbr ?: "") // Service Name

                                    val siteNum = if(assetState.autoMoved){assetState.previousSiteNbr} else {assetState.siteId?:""}
                                    row[idx++] = CsvUtils.escapeAndSanitizeCsvField(siteNum) // Site Number

                                    row[idx++] = CsvUtils.escapeAndSanitizeCsvField(assetServicesRawData?.sublineNbr ?: "") // Subline Number
                                    row[idx++] =  "N" // Covered Site
                                    row[idx++] = CsvUtils.escapeAndSanitizeCsvField(assetServicesRawData?.productId ?: "") // Product ID
                                    row[idx++] = CsvUtils.escapeAndSanitizeCsvField(assetServicesRawData?.serialNbr ?: "") // Serial Number
                                    row[idx++] = CsvUtils.escapeAndSanitizeCsvField(assetState.itemInstanceNbr) // Item Instance Number
                                    row[idx++] = CsvUtils.escapeAndSanitizeCsvField(startDate) // Termination Date
                                    row[idx++] = "109" // Termination Reason
                                    row[idx] = "" // Termination Authorization

                                    csvPrinter.printRecord(row)
                                    if (recordCounter % 100 == 0) {
                                        csvPrinter.flush()
                                        logger.info("Progress: $count / ${pageResult.totalStatesAvailable}")
                                    }
                                }
                            }
                            count++
                        }
                    pageNumber++
                    fileUploadLogService.updateExecutionTime(fileIdentifier, startTs)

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
    override fun processExportFile(baseFileLocation: String, fileIdentifier: String, mcns: List<String>, startTs: Long, fileType: FileType): File {
        val macTerminateBulkFile = File(baseFileLocation, "MAC-Terminate-$fileIdentifier.csv")
        macTerminateBulkFile.createNewFile()
        return macTerminateBulkFile
    }
}