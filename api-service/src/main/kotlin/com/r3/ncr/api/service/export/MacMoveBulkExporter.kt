package com.r3.ncr.api.service.export

import com.r3.ncr.api.model.Asset
import org.apache.commons.csv.CSVFormat
import org.apache.commons.csv.CSVPrinter
import org.slf4j.Logger
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Component
import org.springframework.transaction.annotation.Transactional
import java.io.File
import java.time.LocalDateTime
import javax.persistence.EntityManager


@Component
open class MacMoveBulkExporter(
    private val entityManager: EntityManager
) : BaseBulkExporter() {

    private val logger: Logger = LoggerFactory.getLogger(this::class.java)

    @Transactional
    override fun processExportFile(baseFileLocation: String, fileIdentifier: String): File {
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

                val q = entityManager.createQuery("from Asset where previousCustomerNbr IS NOT NULL or previousSiteNbr IS NOT NULL")
                scrollableResults(q).use { results ->
                    while (results.next()) {
                        val asset = results.get(0) as Asset
                        ++recordCounter
                        csvPrinter.printRecord(
                            *arrayOf(
                                recordCounter, //Record Number
                                "M", //Transaction Type
                                "",// Country Code
                                asset.previousCustomerNbr, //Old/Previous Customer Nbr
                                asset.previousSiteNbr, //Old Site Nbr
                                asset.customer?.customerNbr ?: "", //New Customer Nbr
                                asset.site?.ncrSiteId ?: "", //New Site Nbr
                                "N",  //Move All Products at Site? * Default N
                                asset.productId, //Product Id
                                asset.serialNbr, //Serial Nbr
                                asset.itemInstance, //Item Instance Number (000000)
                                asset.serviceTag, //Service Tag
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
        logger.info("MAC Move file processing stats[Total time(ms), recordCounter]: [" + (System.currentTimeMillis() - startTimeStamp)+", $recordCounter]")
        return macMoveBulkFile
    }

    private val macMoveHeaderArray = arrayOf(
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
        "Transaction Status"
    )

}