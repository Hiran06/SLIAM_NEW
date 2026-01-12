package com.r3.ncr.api.service.export

import com.r3.ncr.api.enums.FileType
import com.r3.ncr.api.model.ServiceTagUpdates
import com.r3.ncr.api.repository.ServiceTagUpdatesRepository
import com.r3.ncr.api.utils.CsvUtils
import org.apache.commons.csv.CSVFormat
import org.apache.commons.csv.CSVPrinter
import org.slf4j.Logger
import org.slf4j.LoggerFactory
import org.springframework.transaction.annotation.Transactional
import java.io.File
import java.time.LocalDateTime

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
    val serviceTagUpdatesRepository: ServiceTagUpdatesRepository
) : IbAddEditBulkExporter() {

    private val logger: Logger = LoggerFactory.getLogger(this::class.java)

    @Transactional
    override fun processExportFile(baseFileLocation: String, fileIdentifier: String, mcns: List<String>, startTs: Long, fileType: FileType): File {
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

                    val serviceTagUpdatesList = serviceTagUpdatesRepository.findRecordsInPendingSync(ServiceTagUpdates.ServiceTagUpdateStatus.PendingSync.name)

                    if (serviceTagUpdatesList.isNotEmpty()) {
                        serviceTagUpdatesList.forEach {
                            ++recordCounter
                            csvPrinter.printRecord(
                                *arrayOf(
                                    CsvUtils.escapeAndSanitizeCsvField(it.get("product_id") as String?), //Sub-Line Name
                                    CsvUtils.escapeAndSanitizeCsvField(it.get("serial_nbr") as String?), //Sub-Line Serial Number
                                    CsvUtils.escapeAndSanitizeCsvField(it.get("item_instance") as String?), //Item Instance Number (000000)
                                    if(it.get("prev_customer_nbr") != "") CsvUtils.escapeAndSanitizeCsvField(it.get("prev_customer_nbr") as String?) else if(it.get("customer_nbr") != "") CsvUtils.escapeAndSanitizeCsvField(
                                        it.get("customer_nbr") as String?
                                    ) else "", //Current Customer Number (00000XX)
                                    "", //New Customer Nbr
                                    if(it.get("prev_site_nbr") != "") CsvUtils.escapeAndSanitizeCsvField(it.get("prev_site_nbr") as String?) else if(it.get("ncr_site_id") != "") CsvUtils.escapeAndSanitizeCsvField(
                                        it.get("ncr_site_id") as String?
                                    )  else "", //Current Site Number(00000000XX)
                                    "", //New Site Nbr
                                    "", //Installed Date(dd-mmm-yyyy)
                                    "",  //External Reference
                                    CsvUtils.escapeAndSanitizeCsvField(it.get("new_service_tag") as String?), //Service Tag
                                    CsvUtils.escapeAndSanitizeCsvField(it.get("country") as String?),  //Country Code
                                    "", //WOT Quote Number
                                    "", //Project Site ID
                                    "", //SPOT ID
                                    "", //Security Risk
                                    "", //Service Tier
                                    CsvUtils.escapeAndSanitizeCsvField(it.get("software_key_id") as String?), //Software Key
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
                    }
                csvPrinter.flush()
            }
        }
        logger.info("IB-Add-Edit-Bulk-Export file processing stats[Total time(ms), recordCounter]: [" + (System.currentTimeMillis() - startTimeStamp) + ", $recordCounter]")
        return ibAddEditFile
    }
}