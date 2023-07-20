package com.r3.ncr.api.service.export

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
open class MacTerminateBulkExporter(
    private val entityManager: EntityManager
) : BaseBulkExporter() {

    private val logger: Logger = LoggerFactory.getLogger(this::class.java)
    @Transactional
    override fun processExportFile(baseFileLocation: String, fileIdentifier: String): File {
        logger.info("Processing MacTerminateBulkExport")
        val startTimeStamp = System.currentTimeMillis()
        val macTerminateBulkFile = File(baseFileLocation, "MAC-Terminate-$fileIdentifier.csv")
        macTerminateBulkFile.createNewFile()
        var recordCounter = 0
        macTerminateBulkFile.bufferedWriter().use { outBufferedWriter ->
            CSVPrinter(outBufferedWriter, CSVFormat.Builder.create().build()).use { csvPrinter ->
                csvPrinter.printRecord((1..macTerminateHeaderArray.size).toList())
                csvPrinter.printRecord("Terminate", "Date", LocalDateTime.now())
                csvPrinter.printRecord(*macTerminateHeaderArray)

            }
        }
        logger.info("MAC Termination file processing stats[Total time(ms), recordCounter]: [" + (System.currentTimeMillis() - startTimeStamp)+", $recordCounter]")
        return macTerminateBulkFile
    }

    private val macTerminateHeaderArray = arrayOf(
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
        "Termination Authorization *",
        "Results",
        "Transaction Status"
    )

}