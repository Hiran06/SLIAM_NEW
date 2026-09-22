package com.r3.ncr.api.service.export.macterminate

import com.r3.ncr.api.enums.FileType
import com.r3.ncr.api.model.AssetServicesRaw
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

open class MacTerminateBulkExporterV2(
    private val entityManager: EntityManager,
    private val assetServicesRawRepository: AssetServicesRawRepository,
    private val fileUploadLogService: FileUploadLogService
) : MacTerminateBulkExporter() {

    private val logger: Logger = LoggerFactory.getLogger(this::class.java)

    companion object {
        private const val PROCESSING_BATCH_SIZE = 1000
    }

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

                val totalCols = macTerminateHeaderArray.size
                val query     = buildTerminationQuery(mcns)

                logger.info("Executing termination query to fetch services to remove")

                val rowBatch = ArrayList<Array<*>>(PROCESSING_BATCH_SIZE)

                scrollableResults(query, 500).use { results ->
                    while (results.next()) {
                        rowBatch.add(results.get() as Array<*>)

                        if (rowBatch.size >= PROCESSING_BATCH_SIZE) {
                            recordCounter += processRowBatch(
                                rowBatch, csvPrinter, totalCols, terminationDate, recordCounter
                            )
                            rowBatch.clear()
                            csvPrinter.flush()
                            fileUploadLogService.updateExecutionTime(fileIdentifier, startTs)
                            logger.info("Progress: $recordCounter records processed")
                        }
                    }
                    // Flush remaining rows
                    if (rowBatch.isNotEmpty()) {
                        recordCounter += processRowBatch(
                            rowBatch, csvPrinter, totalCols, terminationDate, recordCounter
                        )
                    }
                }

                csvPrinter.flush()
            }
        }

        logger.info("MAC Termination file processing stats[Total time(ms), recordCounter]: [${System.currentTimeMillis() - startTimeStamp}, $recordCounter]")
        return macTerminateBulkFile
    }

    // ─────────────────────────────────────────────────────────────────────────────
    // Batch processor – 1 DB query for the entire batch
    // ─────────────────────────────────────────────────────────────────────────────

    private fun processRowBatch(
        batch: List<Array<*>>,
        csvPrinter: CSVPrinter,
        totalCols: Int,
        terminationDate: String,
        offset: Int = 0
    ): Int {
        val allItemInstances = batch.mapNotNull { it[1] as String? }.toSet()

        // ── Single batch query: raw service details for all item instances ────────
        // Key: "itemInstance_serviceNbr"
        val rawServicesByKey: Map<String, AssetServicesRaw> = if (allItemInstances.isNotEmpty()) {
            assetServicesRawRepository.findByItemInstances(allItemInstances)
                .associateBy { "${it.itemInstance}_${it.contractModifier}_${it.contractNbr}_${it.sublineNbr}_${it.serviceNbr}" }
        } else emptyMap()

        var count = 0

        for (row in batch) {
            val itemInstance    = row[1]  as String?
            val serialNbr       = row[2]  as String?
            val productId       = row[3]  as String?
            val country         = row[4]  as String?
            val customerNbr     = row[5]  as String?
            val siteId          = row[6]  as String?
            val autoMoved       = row[7]  as Boolean?
            val previousSiteNbr = row[8]  as String?
            val serviceNbr      = row[9]  as String?
            val sublineNbr      = row[10] as String?
            val contractNbr     = row[11] as String?
            val contractModifier = row[12] as String?

            // ── In-memory lookup – no additional DB call ──────────────────────────
            val rawData = rawServicesByKey["${itemInstance}_${contractModifier}_${contractNbr}_${sublineNbr}_${serviceNbr}"]

            val csvRow = MutableList(totalCols) { "" }
            var idx = 0

            csvRow[idx++] = (offset + ++count).toString()
            csvRow[idx++] = "T"
            csvRow[idx++] = CsvUtils.escapeAndSanitizeCsvField(rawData?.country         ?: country)
            csvRow[idx++] = "S"
            csvRow[idx++] = CsvUtils.escapeAndSanitizeCsvField(rawData?.customerNbr     ?: customerNbr)
            csvRow[idx++] = CsvUtils.escapeAndSanitizeCsvField(rawData?.contractNbr     ?: contractNbr)
            csvRow[idx++] = CsvUtils.escapeAndSanitizeCsvField(rawData?.contractModifier ?: contractModifier)
            csvRow[idx++] = "" // Suspend Credits
            csvRow[idx++] = CsvUtils.escapeAndSanitizeCsvField(rawData?.serviceLineNbr  ?: "")
            csvRow[idx++] = CsvUtils.escapeAndSanitizeCsvField(serviceNbr)
            csvRow[idx++] = CsvUtils.escapeAndSanitizeCsvField(if (autoMoved == true) previousSiteNbr else siteId)
            csvRow[idx++] = CsvUtils.escapeAndSanitizeCsvField(rawData?.sublineNbr      ?: "")
            csvRow[idx++] = "N"
            csvRow[idx++] = CsvUtils.escapeAndSanitizeCsvField(rawData?.productId       ?: productId)
            csvRow[idx++] = CsvUtils.escapeAndSanitizeCsvField(rawData?.serialNbr       ?: serialNbr)
            csvRow[idx++] = CsvUtils.escapeAndSanitizeCsvField(itemInstance)
            csvRow[idx++] = CsvUtils.escapeAndSanitizeCsvField(terminationDate)
            csvRow[idx++] = "109"
            csvRow[idx]   = ""

            csvPrinter.printRecord(csvRow)
        }

        return count
    }

    // ─────────────────────────────────────────────────────────��───────────────────
    // Query builder
    // ─────────────────────────────────────────────────────────────────────────────

    private fun buildTerminationQuery(mcns: List<String>): jakarta.persistence.Query {
        val customerFilter = if (mcns.isNotEmpty()) {
            "AND cust.customer_nbr IN (${mcns.joinToString(",") { "'$it'" }})"
        } else ""

        val q = entityManager.createNativeQuery(
            """
            SELECT DISTINCT
                a.id             AS asset_id,
                a.item_instance,
                a.serial_nbr,
                a.product_id,
                a.country,
                cust.customer_nbr,
                site.ncr_site_id AS site_id,
                a.auto_moved,
                a.prev_site_nbr,
                se.service_nbr,
                se.subline_nbr   AS subline_nbr,
                c.contract_nbr,
                c.contract_modifier
            FROM suggested_entitlements se
            INNER JOIN assets    a    ON a.id    = se.asset_id
            INNER JOIN customers cust ON cust.id = a.customer_id
            INNER JOIN sites     site ON site.id = a.site_id
            LEFT  JOIN contracts c    ON c.id    = se.contract_id
            WHERE se.recommended_action = 'REMOVE'
              AND se.is_active  = true
              AND a.is_active   = true
              AND a.is_deleted  = false
              AND a.ib_status  != 'D'
              $customerFilter
            ORDER BY a.item_instance, se.service_nbr
            """.trimIndent()
        )

        q.unwrap(NativeQuery::class.java)
            .addScalar("asset_id",          String::class.java)
            .addScalar("item_instance",      String::class.java)
            .addScalar("serial_nbr",         String::class.java)
            .addScalar("product_id",         String::class.java)
            .addScalar("country",            String::class.java)
            .addScalar("customer_nbr",       String::class.java)
            .addScalar("site_id",            String::class.java)
            .addScalar("auto_moved",         java.lang.Boolean::class.java)
            .addScalar("prev_site_nbr",      String::class.java)
            .addScalar("service_nbr",        String::class.java)
            .addScalar("subline_nbr",        String::class.java)
            .addScalar("contract_nbr",       String::class.java)
            .addScalar("contract_modifier",  String::class.java)

        return q
    }
}