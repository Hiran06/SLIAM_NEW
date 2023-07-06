package com.r3.ncr.api.service.export

import com.r3.ncr.api.extensions.ZipManager
import com.r3.ncr.api.model.Asset
import org.apache.commons.csv.CSVFormat
import org.apache.commons.csv.CSVPrinter
import org.hibernate.ScrollableResults
import org.slf4j.Logger
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Component
import java.io.File
import javax.persistence.EntityManager


@Component
class CompleteBulkExporter(
    private val entityManager: EntityManager
) : BaseBulkExporter() {

    private val logger: Logger = LoggerFactory.getLogger(this::class.java)

    override fun processExportFile(baseFileLocation: String): File {

        val newFileName = "Complete-Extract-" + System.currentTimeMillis() + ".zip"
        val exportFile = File(baseFileLocation, newFileName)
        exportFile.createNewFile()
        val ibAddEditFile = generateIBAddEditExportFile(baseFileLocation)
        try {
            ZipManager.zip(listOf(ibAddEditFile), exportFile)
        } finally {
            ibAddEditFile.delete()
        }
        return exportFile
    }

    private val ibAddEditHeaderArray = arrayOf(
        "Product ID*(0000-0000-0000)",
        "Serial Number (Max 20 Characters)",
        "Item Instance Number(000000)",
        "Current Customer Number",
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

    private fun generateIBAddEditExportFile(parentDir: String): File {
        val startTimeStamp = System.currentTimeMillis()
        val ibAddEditFile = File(parentDir, "IB-Add-Edit-$startTimeStamp.csv")
        ibAddEditFile.createNewFile()

        ibAddEditFile.bufferedWriter().use { outBufferedWriter ->
            CSVPrinter(outBufferedWriter, CSVFormat.Builder.create().build()).use { csvPrinter ->
                csvPrinter.printRecord("Install Base Equipment Script")
                csvPrinter.printRecord((1..ibAddEditHeaderArray.size).toList())
                csvPrinter.printRecord(*ibAddEditHeaderArray)

                val q = entityManager.createQuery("from Asset")
                scrollableResults(q).use { results ->
                    while (results.next()) {
                        val asset: Asset = results.get(0) as Asset
                        csvPrinter.printRecord(
                            *arrayOf(
                                asset.productId, //Sub-Line Name
                                asset.serialNbr, //Sub-Line Serial Number
                                asset.itemInstance, //Item Instance Number (000000)
                                asset.customer?.customerNbr ?: "", //Current Customer Number (00000XX)
                                "", //New Customer Nbr
                                asset.site?.ncrSiteId ?: "", //Current Site Number(00000000XX)
                                "", //New Site Nbr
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
        logger.info("Total time(ms) taken to prepare IB-Add-Edit file: " + (System.currentTimeMillis() - startTimeStamp))
        return ibAddEditFile
    }

}