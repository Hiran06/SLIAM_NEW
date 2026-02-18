package com.r3.ncr.api.service.export

import com.r3.ncr.api.enums.FileType
import com.r3.ncr.api.model.SiteNameUpdates
import com.r3.ncr.api.repository.SiteNameUpdatesRepository
import com.r3.ncr.api.utils.CsvUtils
import org.apache.commons.csv.CSVFormat
import org.apache.commons.csv.CSVPrinter
import org.slf4j.Logger
import org.slf4j.LoggerFactory
import org.springframework.transaction.annotation.Transactional
import java.io.File
import java.time.LocalDateTime

abstract class CDMAddEditBulkExporter : BaseBulkExporter() {

    protected val cdmAddEditHeaderArray = arrayOf(
        "Operating Unit",
        "MCN/Account No.",
        "NCR Site Id",
        "Site Name"
    )

}

open class CDMAddEditBulkExporterImpl(
    val siteNameUpdatesRepository: SiteNameUpdatesRepository
) : CDMAddEditBulkExporter() {

    private val logger: Logger = LoggerFactory.getLogger(this::class.java)

    @Transactional
    override fun processExportFile(baseFileLocation: String, fileIdentifier: String, mcns: List<String>, startTs: Long, fileType: FileType): File {
        logger.info("Processing CDMAddEditBulkExporter")
        val startTimeStamp = System.currentTimeMillis()
        val cdmAddEditFile = File(baseFileLocation, "CDM-Update-$fileIdentifier.csv")
        cdmAddEditFile.createNewFile()
        var recordCounter = 0
        cdmAddEditFile.bufferedWriter().use { outBufferedWriter ->
            CSVPrinter(outBufferedWriter, CSVFormat.Builder.create().build()).use { csvPrinter ->
                csvPrinter.printRecord((1..cdmAddEditHeaderArray.size).toList())
                csvPrinter.printRecord("Install Base Equipment Script", "Date", LocalDateTime.now())
                csvPrinter.printRecord(*cdmAddEditHeaderArray)

                    val siteNameUpdatesList = siteNameUpdatesRepository.findRecordsInPendingSync(SiteNameUpdates.SiteNameUpdateStatus.PendingSync.name)

                    if (siteNameUpdatesList.isNotEmpty()) {
                        siteNameUpdatesList.forEach {
                            ++recordCounter
                            csvPrinter.printRecord(
                                *arrayOf(
                                    CsvUtils.escapeAndSanitizeCsvField(it.get("operating_unit") as String?), //Operating Unit
                                    CsvUtils.escapeAndSanitizeCsvField(it.get("customer_nbr") as String?), //Customer Number
                                    CsvUtils.escapeAndSanitizeCsvField(it.get("ncr_site_id") as String?), //NCR Site Id
                                    CsvUtils.escapeAndSanitizeCsvField(it.get("new_site_name") as String?) // Site Name
                                )
                            )
                            if (recordCounter % 50 == 0) {
                                csvPrinter.flush()
                            }
                        }
                    }
                csvPrinter.flush()
            }
        }
        logger.info("CDM-Update file processing stats[Total time(ms), recordCounter]: [" + (System.currentTimeMillis() - startTimeStamp) + ", $recordCounter]")
        return cdmAddEditFile
    }
}