package com.r3.ncr.api.service.export.macterminate

import com.r3.ncr.api.enums.FileType
import com.r3.ncr.api.repository.AssetServicesRawRepository
import com.r3.ncr.api.service.FileUploadLogService
import com.r3.ncr.api.utils.CsvUtils
import jakarta.persistence.EntityManager
import org.apache.commons.csv.CSVFormat
import org.apache.commons.csv.CSVPrinter
import org.hibernate.query.NativeQuery
import org.slf4j.Logger
import org.slf4j.LoggerFactory
import org.springframework.transaction.annotation.Transactional
import java.io.File
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

/**
 * MacTerminate Bulk Exporter V2 implementation that fetches data from off-ledger database
 * focusing on suggested entitlements with REMOVE action.
 * 
 * This implementation queries:
 * - Suggested entitlements with REMOVE recommendation
 * - Assets, contracts, services from relational database
 * - Asset services raw data for additional service information
 */
open class MacTerminateBulkExporterV2(
    private val entityManager: EntityManager,
    private val assetServicesRawRepository: AssetServicesRawRepository,
    private val fileUploadLogService: FileUploadLogService
) : MacTerminateBulkExporter() {

    private val logger: Logger = LoggerFactory.getLogger(this::class.java)

    @Transactional
    override fun processExportFile(
        baseFileLocation: String,
        fileIdentifier: String,
        mcns: List<String>,
        startTs: Long,
        fileType: FileType
    ): File {
        logger.info("Processing MacTerminateBulkExportV2 using off-ledger database")
        val startTimeStamp = System.currentTimeMillis()
        val dateFormatter = DateTimeFormatter.ofPattern("dd-MMM-yyyy")
        val terminationDate = LocalDate.now().format(dateFormatter)
        val macTerminateBulkFile = File(baseFileLocation, "MAC-Terminate-$fileIdentifier.csv")
        macTerminateBulkFile.createNewFile()

        var recordCounter = 0

        macTerminateBulkFile.bufferedWriter().use { outBufferedWriter ->
            CSVPrinter(outBufferedWriter, CSVFormat.Builder.create().build()).use { csvPrinter ->
                csvPrinter.printRecord((1..macTerminateHeaderArray.size).toList())
                csvPrinter.printRecord("Terminate", "Date", LocalDateTime.now())
                csvPrinter.printRecord(*macTerminateHeaderArray)
                
                val headers = macTerminateHeaderArray.toList()
                val totalCols = headers.size

                // Query to fetch suggested entitlements with REMOVE action
                val query = buildTerminationQuery(mcns)
                
                logger.info("Executing termination query to fetch services to remove")
                scrollableResults(query, 500).use { results ->
                    while (results.next()) {
                        val row = results.get() as Array<*>

                        val assetId = row[0] as String?
                        val itemInstance = row[1] as String?
                        val serialNbr = row[2] as String?
                        val productId = row[3] as String?
                        val country = row[4] as String?
                        val customerNbr = row[5] as String?
                        val siteId = row[6] as String?
                        val autoMoved = row[7] as Boolean?
                        val previousSiteNbr = row[8] as String?
                        val serviceNbr = row[9] as String?
                        val contractId = row[10] as String?
                        val contractNbr = row[11] as String?
                        val contractModifier = row[12] as String?
                        
                        // Fetch additional service data from asset_services_raw
                        val assetServicesRawData = if (itemInstance != null && serviceNbr != null) {
                            assetServicesRawRepository.findByItemInstanceAndServiceNbr(itemInstance, serviceNbr)?.firstOrNull()
                        } else null

                        val csvRow = MutableList(totalCols) { "" }
                        var idx = 0

                        csvRow[idx++] = (++recordCounter).toString() // Row #
                        csvRow[idx++] = "T" // Transaction Type (Terminate)
                        csvRow[idx++] = CsvUtils.escapeAndSanitizeCsvField(
                            assetServicesRawData?.country ?: country
                        ) // Country Code
                        csvRow[idx++] = "S" // Terminate Level (Subline)
                        csvRow[idx++] = CsvUtils.escapeAndSanitizeCsvField(
                            assetServicesRawData?.customerNbr ?: customerNbr
                        ) // Customer Number
                        csvRow[idx++] = CsvUtils.escapeAndSanitizeCsvField(
                            assetServicesRawData?.contractNbr ?: contractNbr
                        ) // Contract Number
                        csvRow[idx++] = CsvUtils.escapeAndSanitizeCsvField(
                            assetServicesRawData?.contractModifier ?: contractModifier
                        ) // Modifier Number
                        csvRow[idx++] = "" // Suspend Credits
                        csvRow[idx++] = CsvUtils.escapeAndSanitizeCsvField(
                            assetServicesRawData?.serviceLineNbr ?: ""
                        ) // Service Line Number
                        csvRow[idx++] = CsvUtils.escapeAndSanitizeCsvField(serviceNbr) // Service Name

                        // Handle site number - use previous site if auto-moved
                        val siteNum = if (autoMoved == true) previousSiteNbr else siteId
                        csvRow[idx++] = CsvUtils.escapeAndSanitizeCsvField(siteNum) // Site Number

                        csvRow[idx++] = CsvUtils.escapeAndSanitizeCsvField(
                            assetServicesRawData?.sublineNbr ?: ""
                        ) // Subline Number
                        csvRow[idx++] = "N" // Covered Site?
                        csvRow[idx++] = CsvUtils.escapeAndSanitizeCsvField(
                            assetServicesRawData?.productId ?: productId
                        ) // Product ID
                        csvRow[idx++] = CsvUtils.escapeAndSanitizeCsvField(
                            assetServicesRawData?.serialNbr ?: serialNbr
                        ) // Serial Number
                        csvRow[idx++] = CsvUtils.escapeAndSanitizeCsvField(itemInstance) // Item Instance Number
                        csvRow[idx++] = CsvUtils.escapeAndSanitizeCsvField(terminationDate) // Termination Date
                        csvRow[idx++] = "109" // Termination Reason (standard reason code)
                        csvRow[idx] = "" // Termination Authorization

                        csvPrinter.printRecord(csvRow)

                        if (recordCounter % 100 == 0) {
                            csvPrinter.flush()
                            logger.info("Progress: $recordCounter records processed")
                        }

                        if (results.rowNumber % 50 == 0) {
                            fileUploadLogService.updateExecutionTime(fileIdentifier, startTs)
                        }
                    }
                }
                
                csvPrinter.flush()
            }
        }

        logger.info("MAC Termination file processing stats[Total time(ms), recordCounter]: [${System.currentTimeMillis() - startTimeStamp}, $recordCounter]")
        return macTerminateBulkFile
    }

    /**
     * Build the native query to fetch services that should be terminated.
     * Queries suggested_entitlements with REMOVE action joined with assets, services, contracts, etc.
     */
    private fun buildTerminationQuery(mcns: List<String>): jakarta.persistence.Query {
        val customerFilter = if (mcns.isNotEmpty()) {
            "AND cust.customer_nbr IN (${mcns.joinToString(",") { "'$it'" }})"
        } else {
            ""
        }

        val q = entityManager.createNativeQuery(
            """
            SELECT DISTINCT
                a.id as asset_id,
                a.item_instance,
                a.serial_nbr,
                a.product_id,
                a.country,
                cust.customer_nbr,
                site.ncr_site_id as site_id,
                a.auto_moved,
                a.prev_site_nbr,
                se.service_nbr,
                se.contract_id,
                c.contract_nbr,
                c.contract_modifier
            FROM suggested_entitlements se
            INNER JOIN assets a ON a.id = se.asset_id
            INNER JOIN customers cust ON cust.id = a.customer_id
            INNER JOIN sites site ON site.id = a.site_id
            LEFT JOIN contracts c ON c.id = se.contract_id
            WHERE se.recommended_action = 'REMOVE'
                AND se.is_active = true
                AND a.is_active = true
                AND a.is_deleted = false
                AND a.ib_status != 'D'
                $customerFilter
            ORDER BY a.item_instance, se.service_nbr
            """.trimIndent()
        )

        q.unwrap(NativeQuery::class.java)
            .addScalar("asset_id", String::class.java)
            .addScalar("item_instance", String::class.java)
            .addScalar("serial_nbr", String::class.java)
            .addScalar("product_id", String::class.java)
            .addScalar("country", String::class.java)
            .addScalar("customer_nbr", String::class.java)
            .addScalar("site_id", String::class.java)
            .addScalar("auto_moved", java.lang.Boolean::class.java)
            .addScalar("prev_site_nbr", String::class.java)
            .addScalar("service_nbr", String::class.java)
            .addScalar("contract_id", String::class.java)
            .addScalar("contract_nbr", String::class.java)
            .addScalar("contract_modifier", String::class.java)

        return q
    }
}