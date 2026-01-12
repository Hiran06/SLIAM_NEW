package com.r3.ncr.api.service.export

import com.r3.ncr.api.enums.FileType
import com.r3.ncr.api.extensions.ZipManager
import com.r3.ncr.api.utils.CsvUtils
import jakarta.persistence.EntityManager
import org.apache.commons.csv.CSVFormat
import org.apache.commons.csv.CSVPrinter
import org.slf4j.Logger
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Component
import org.springframework.transaction.annotation.Transactional
import java.io.File
import java.time.LocalDate
import java.time.LocalDateTime


@Component
open class UnknownSiteReportExporter(
    private val entityManager: EntityManager,
    private val zipManager: ZipManager
) : BaseBulkExporter() {

    private val logger: Logger = LoggerFactory.getLogger(this::class.java)
    @Transactional
    override fun processExportFile(baseFileLocation: String, fileIdentifier: String, mcns: List<String>, startTs: Long, fileType: FileType): File {
        val exportZipFile = File(baseFileLocation, "Unknown-Site-GeoScan-Report-$fileIdentifier.zip")
        exportZipFile.createNewFile()
        val exportFiles = processUnknownGeoScanReportExportFile(baseFileLocation, fileIdentifier)
        try {
            zipManager.zip(listOf(exportFiles), exportZipFile)
        } finally {
            exportFiles.delete()
        }
        return exportZipFile
    }

    private fun processUnknownGeoScanReportExportFile(baseFileLocation: String, fileIdentifier: String): File {
        logger.info("Processing Unknown GeoScanned Site Report Exporter")
        val startTimeStamp = System.currentTimeMillis()
        val unknownSiteReportFile = File(baseFileLocation, "Unknown-Site-Report-$fileIdentifier.csv")
        unknownSiteReportFile.createNewFile()
        var recordCounter = 0
        unknownSiteReportFile.bufferedWriter().use { outBufferedWriter ->
            CSVPrinter(outBufferedWriter, CSVFormat.Builder.create().build()).use { csvPrinter ->
                csvPrinter.printRecord("Unknown Site Report", "Date", LocalDateTime.now())
                csvPrinter.printRecord((1..unknownSiteHeaderArray.size).toList())
                csvPrinter.printRecord(*unknownSiteHeaderArray)

                val q = entityManager.createQuery(
                    StringBuilder()
                        .append("select itemInstance, productId, serialNbr, scanLatitude, scanLongitude, ")
                        .append("customer.customerName, customer.customerNbr, lastScannedTimeStamp, assetDescription, site.ncrSiteId ")
                        .append("from Asset where newLocationScan = true")
                        .toString()
                )
                scrollableResults(q).use { results ->
                    while (results.next()) {
                        val row = results.get() as Array<*>
                        val itemInstance = row[0]                   // Entity, or project type
                        val productId = row[1] as String?           // Make nullable if nullable in DB
                        val serialNbr = row[2] as String?
                        val scanLatitude = row[3] as String?
                        val scanLongitude = row[4] as String?
                        val customerName = row[5] as String?
                        val customerNbr = row[6] as String?
                        val lastScannedTimeStamp = row[7] as LocalDate? // Or Timestamp/Instant, adapt type if needed
                        val assetDescription = row[8] as String?
                        val ncrSiteId = row[9] as String?

                        csvPrinter.printRecord(
                            *arrayOf(
                                ++recordCounter,
                                CsvUtils.escapeAndSanitizeCsvField(itemInstance as String?), //ItemInstance Number
                                CsvUtils.escapeAndSanitizeCsvField(productId), //Product Id
                                CsvUtils.escapeAndSanitizeCsvField(serialNbr ?: ""), //Serial Nbr
                                CsvUtils.escapeAndSanitizeCsvField(scanLatitude), //Scan Latitude
                                CsvUtils.escapeAndSanitizeCsvField(scanLongitude), //Scan Longitude
                                CsvUtils.escapeAndSanitizeCsvField(customerName), //Customer Name
                                CsvUtils.escapeAndSanitizeCsvField(customerNbr), //Customer Nbr
                                CsvUtils.escapeAndSanitizeCsvField(assetDescription), //Asset Description
                                lastScannedTimeStamp, //LastScanned TimeStamp
                                CsvUtils.escapeAndSanitizeCsvField(ncrSiteId) //Current Ncr Site Id
                            )
                        )
                        if (results.rowNumber % 50 == 0) {
                            csvPrinter.flush()
                        }
                    }
                }
            }
        }
        logger.info("GeoScanned Unknown Site Report file processing stats[Total time(ms), recordCounter]: [" + (System.currentTimeMillis() - startTimeStamp)+", $recordCounter]")
        return unknownSiteReportFile
    }

    private val unknownSiteHeaderArray = arrayOf(
        "#Row",
        "Item Instance Nbr",
        "Asset Product ID",
        "Asset Serial Nbr",
        "Unknown Location Scanned Latitude",
        "Unknown Location Scanned Longitude",
        "Customer Name",
        "CustomerNbr/MCN",
        "Item Description",
        "Last Scanned Timestamp",
        "Current Site"
    )

}