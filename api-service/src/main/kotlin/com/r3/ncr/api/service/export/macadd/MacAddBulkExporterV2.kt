package com.r3.ncr.api.service.export.macadd

import com.r3.ncr.api.enums.FileType
import com.r3.ncr.api.model.AssetClassServiceMap
import com.r3.ncr.api.model.ServiceCoverage
import com.r3.ncr.api.model.ServiceCoverageWeekDay
import com.r3.ncr.api.model.enum.CoverageWeekDay
import com.r3.ncr.api.repository.AssetClassServiceMapRepository
import com.r3.ncr.api.repository.AssetServicesRawRepository
import com.r3.ncr.api.repository.ServiceCoverageRepository
import com.r3.ncr.api.service.FileUploadLogService
import com.r3.ncr.api.utils.CsvUtils
import com.r3.ncr.cordapp.states.contract.ContractCategory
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


open class MacAddBulkExporterV2(
    private val entityManager: EntityManager,
    private val serviceCoverageRepository: ServiceCoverageRepository,
    private val assetClassServiceMapRepository: AssetClassServiceMapRepository,
    private val assetServicesRawRepository: AssetServicesRawRepository,
    private val fileUploadLogService: FileUploadLogService
) : MacAddBulkExporter() {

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
        logger.info("Processing MacAddBulkExportV2 using off-ledger database")
        val startTimeStamp = System.currentTimeMillis()
        val dateFormatter = DateTimeFormatter.ofPattern("dd-MMM-yyyy")
        val macAddBulkFile = File(baseFileLocation, "MAC-ADD-$fileIdentifier.csv")
        macAddBulkFile.createNewFile()

        /** Preload – loaded once, reused for every row **/
        logger.info("Preloading Initial Data")
        val preloadStartTime = System.currentTimeMillis()
        val serviceCoverageMap = populateServiceCoverageMap()
        val customerAssetClassServicesCache = prepareCustomerAssetClassCache()
        val assetClassServiceDataCache  = prepareAssetClassServiceDataCache()
        logger.info("Preloading complete. Time Taken(ms): ${System.currentTimeMillis() - preloadStartTime}")

        var recordCounter = 0

        macAddBulkFile.bufferedWriter().use { outBufferedWriter ->
            CSVPrinter(outBufferedWriter, CSVFormat.Builder.create().build()).use { csvPrinter ->
                csvPrinter.printRecord((1..macAddHeaderArray.size).toList())
                csvPrinter.printRecord("Add", "Date", LocalDateTime.now())
                csvPrinter.printRecord(*macAddHeaderArray)

                val totalCols = macAddHeaderArray.size
                val query     = buildAddQuery(mcns)

                logger.info("Executing add query to fetch services to add")

                // Collect cursor rows into a batch; flush when batch is full
                val rowBatch = ArrayList<Array<*>>(PROCESSING_BATCH_SIZE)

                scrollableResults(query, 500).use { results ->
                    while (results.next()) {
                        rowBatch.add(results.get() as Array<*>)

                        if (rowBatch.size >= PROCESSING_BATCH_SIZE) {
                            recordCounter += processRowBatch(
                                rowBatch, csvPrinter, totalCols,
                                serviceCoverageMap, customerAssetClassServicesCache,
                                assetClassServiceDataCache, dateFormatter, recordCounter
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
                            rowBatch, csvPrinter, totalCols,
                            serviceCoverageMap, customerAssetClassServicesCache,
                            assetClassServiceDataCache, dateFormatter, recordCounter
                        )
                    }
                }

                csvPrinter.flush()
            }
        }

        logger.info("MAC Add file processing stats[Total time(ms), recordCounter]: [${System.currentTimeMillis() - startTimeStamp}, $recordCounter]")
        return macAddBulkFile
    }

    // ─────────────────────────────────────────────────────────────────────────────
    // Batch processor  – 2 DB queries for the entire batch, everything else is Map
    // ─────────────────────────────────────────────────────────────────────────────

    private fun processRowBatch(
        batch: List<Array<*>>,
        csvPrinter: CSVPrinter,
        totalCols: Int,
        serviceCoverageMap: Map<String, ServiceCoverage>,
        customerAssetClassServicesCache: Map<String, Map<String, List<String>>>,
        assetClassServiceDataCache: Map<String, AssetClassServiceMap>,
        dateFormatter: DateTimeFormatter,
        offset: Int = 0
    ): Int {
        val allItemInstances      = batch.mapNotNull { it[1] as String? }.toSet()
        val autoMovedInstances    = batch.filter { (it[8] as? Boolean) == true }
                                         .mapNotNull { it[1] as String? }.toSet()

        // ── Batch query 1: raw service details for all item instances in the batch ─
        // Key: "itemInstance_serviceNbr"
        val rawServicesByKey = if (allItemInstances.isNotEmpty()) {
            assetServicesRawRepository.findByItemInstances(allItemInstances)
                .groupBy { "${it.itemInstance}_${it.serviceNbr}" }
        } else emptyMap()

        // ── Batch query 2: warranty services (only auto-moved assets need this) ────
        val warrantyByItemInstance = if (autoMovedInstances.isNotEmpty()) {
            assetServicesRawRepository.findWarrantyContractForAsset(autoMovedInstances)
                .groupBy { it.itemInstance }
        } else emptyMap()

        var count = 0

        for (row in batch) {
            val itemInstance      = row[1]  as String?
            val serialNbr         = row[2]  as String?
            val productId         = row[3]  as String?
            val country           = row[4]  as String?
            val customerNbr       = row[5]  as String?
            val siteId            = row[6]  as String?
            val assetClass        = row[7]  as String?
            val autoMoved         = row[8]  as Boolean?
            val serviceNbr        = row[9]  as String?
            val contractNbr       = row[11] as String?
            val contractModifier  = row[12] as String?
            val contractEndDateSql = row[13] as java.sql.Date?
            val nacFlag           = row[14] as Boolean?

            val contractEndDate           = contractEndDateSql?.toLocalDate()
            val effectiveContractNbr      = if (nacFlag == true) "-1" else (contractNbr      ?: "-1")
            val effectiveContractModifier = if (nacFlag == true) "-"  else (contractModifier ?: "-")

            // ── In-memory lookups only – zero additional DB calls ─────────────────
            val assetServicesRawData = rawServicesByKey["${itemInstance}_${serviceNbr}"]?.firstOrNull()

            val serviceList = customerAssetClassServicesCache[customerNbr]
                ?.get("${assetClass}_${productId}")
                ?: customerAssetClassServicesCache[customerNbr]?.get(assetClass)

            val assetClassServiceData = lookupAssetClassServiceData(
                assetClassServiceDataCache, customerNbr, assetClass, productId, serviceNbr
            )

            val warrantyServices = if (autoMoved == true) {
                warrantyByItemInstance[itemInstance] ?: emptyList()
            } else emptyList()

            val warrantyServicesNbrs          = warrantyServices.map { it.serviceNbr }
            val isWarrantyServiceForAutoMoved = warrantyServicesNbrs.contains(serviceNbr) && (autoMoved == true)

            if (serviceList == null || serviceList.contains(serviceNbr) || assetClassServiceData != null || isWarrantyServiceForAutoMoved) {

                val coverageName = when {
                    isWarrantyServiceForAutoMoved ->
                        if (assetServicesRawData?.coverageCode.isNullOrBlank()) "TBD"
                        else assetServicesRawData!!.coverageCode!!
                    assetClassServiceData != null -> assetClassServiceData.coverage ?: ""
                    else -> "TBD"
                }

                val serviceStartDate = when {
                    warrantyServices.isEmpty() -> {
                        assetServicesRawData?.updatedAt?.toLocalDate()?.format(dateFormatter)
                            ?: LocalDate.now().format(dateFormatter)
                    }
                    assetClassServiceData != null && assetServicesRawData == null -> {
                        warrantyServices.mapNotNull { it.subLineStartDate }.minOrNull()
                            ?.format(dateFormatter) ?: LocalDate.now().format(dateFormatter)
                    }
                    assetClassServiceData != null -> {
                        assetServicesRawData?.updatedAt?.toLocalDate()?.format(dateFormatter)
                            ?: LocalDate.now().format(dateFormatter)
                    }
                    else -> {
                        val minStartDate = warrantyServices.mapNotNull { it.subLineStartDate }.minOrNull()
                            ?: LocalDate.now()
                        if (assetServicesRawData?.contractCategory == ContractCategory.WARRANTY) {
                            assetServicesRawData.updatedAt.toLocalDate().format(dateFormatter)
                        } else {
                            minStartDate.format(dateFormatter)
                        }
                    }
                }

                val serviceCoverage  = serviceCoverageMap[coverageName]
                val weekDayCoverageMap = serviceCoverage?.serviceCoverageWeekDays
                    ?.associateBy({ it.weekDay }, { it })

                val csvRow = MutableList(totalCols) { "" }
                var idx = 0

                csvRow[idx++] = (offset + ++count).toString()                             // Row # (globally sequential)
                csvRow[idx++] = "A"
                csvRow[idx++] = CsvUtils.escapeAndSanitizeCsvField(country)
                csvRow[idx++] = "L"
                csvRow[idx++] = CsvUtils.escapeAndSanitizeCsvField(customerNbr)
                csvRow[idx++] = CsvUtils.escapeAndSanitizeCsvField(effectiveContractNbr)
                csvRow[idx++] = CsvUtils.escapeAndSanitizeCsvField(effectiveContractModifier)
                csvRow[idx++] = ""
                csvRow[idx++] = CsvUtils.escapeAndSanitizeCsvField(serviceNbr)
                csvRow[idx++] = ""; csvRow[idx++] = ""
                csvRow[idx++] = CsvUtils.escapeAndSanitizeCsvField(siteId)
                repeat(30) { csvRow[idx++] = "" }

                csvRow[idx++] = "N"
                csvRow[idx++] = CsvUtils.escapeAndSanitizeCsvField(coverageName)
                csvRow[idx++] = ""
                csvRow[idx++] = CsvUtils.escapeAndSanitizeCsvField(serviceCoverage?.description ?: "")
                csvRow[idx++] = CsvUtils.escapeAndSanitizeCsvField(serviceCoverage?.ceMeet ?: "")
                csvRow[idx++] = ""; csvRow[idx++] = ""; csvRow[idx++] = ""

                CoverageWeekDay.entries.forEach { day ->
                    prepareWeekDayServiceCoverageArray(weekDayCoverageMap?.get(day))
                        .forEach { csvRow[idx++] = CsvUtils.escapeAndSanitizeCsvField(it) }
                }

                csvRow[idx++] = CsvUtils.escapeAndSanitizeCsvField(serviceCoverage?.serviceSeverity ?: "")
                csvRow[idx++] = CsvUtils.escapeAndSanitizeCsvField(serviceCoverage?.serviceNbdFlag ?: "")
                csvRow[idx++] = CsvUtils.escapeAndSanitizeCsvField(serviceCoverage?.serviceNbdResponseCritical ?: "")
                csvRow[idx++] = CsvUtils.escapeAndSanitizeCsvField(serviceCoverage?.serviceNbdResponseUrgent ?: "")
                csvRow[idx++] = CsvUtils.escapeAndSanitizeCsvField(serviceCoverage?.serviceNbdResponseNonUrgent ?: "")
                csvRow[idx++] = CsvUtils.escapeAndSanitizeCsvField(serviceCoverage?.serviceNbdResponseAppointment ?: "")
                csvRow[idx++] = CsvUtils.escapeAndSanitizeCsvField(serviceCoverage?.serviceNbdResponseExceptionA ?: "")
                csvRow[idx++] = CsvUtils.escapeAndSanitizeCsvField(serviceCoverage?.serviceNbdResponseExceptionB ?: "")
                csvRow[idx++] = CsvUtils.escapeAndSanitizeCsvField(serviceCoverage?.serviceNbdResolveCritical ?: "")
                csvRow[idx++] = CsvUtils.escapeAndSanitizeCsvField(serviceCoverage?.serviceNbdResolveUrgent ?: "")
                csvRow[idx++] = CsvUtils.escapeAndSanitizeCsvField(serviceCoverage?.serviceNbdResolveNonUrgent ?: "")
                csvRow[idx++] = CsvUtils.escapeAndSanitizeCsvField(serviceCoverage?.serviceNbdResolveAppointment ?: "")
                csvRow[idx++] = CsvUtils.escapeAndSanitizeCsvField(serviceCoverage?.serviceNbdResolveExceptionA ?: "")
                csvRow[idx++] = CsvUtils.escapeAndSanitizeCsvField(serviceCoverage?.serviceNbdResolveExceptionB ?: "")
                csvRow[idx++] = CsvUtils.escapeAndSanitizeCsvField(serviceCoverage?.holidayCoverage ?: "")
                csvRow[idx++] = ""; csvRow[idx++] = ""; csvRow[idx++] = ""

                csvRow[idx++] = "Product"
                csvRow[idx++] = CsvUtils.escapeAndSanitizeCsvField(productId)
                csvRow[idx++] = CsvUtils.escapeAndSanitizeCsvField(serialNbr ?: "")
                csvRow[idx++] = CsvUtils.escapeAndSanitizeCsvField(itemInstance)
                csvRow[idx++] = ""
                csvRow[idx++] = CsvUtils.escapeAndSanitizeCsvField(serviceStartDate)
                csvRow[idx++] = CsvUtils.escapeAndSanitizeCsvField(
                    if (effectiveContractNbr == "-1") "" else contractEndDate?.format(dateFormatter) ?: ""
                )
                csvRow[idx++] = "Y"; csvRow[idx++] = "Y"; csvRow[idx++] = "N"
                csvRow[idx++] = ""; csvRow[idx++] = ""
                csvRow[idx++] = "Full Duration"
                repeat(13) { csvRow[idx++] = "" }

                val quoteNbr = assetServicesRawData?.quoteNbr?.takeIf { it.isNotBlank() }
                    ?: assetClassServiceData?.quoteNbr
                csvRow[idx++] = CsvUtils.escapeAndSanitizeCsvField(quoteNbr)
                csvRow[idx++] = ""; csvRow[idx++] = ""

                csvRow[idx++] = CsvUtils.escapeAndSanitizeCsvField(when {
                    assetClassServiceData != null -> assetClassServiceData.annualRate?.toString() ?: ""
                    assetServicesRawData  != null -> assetServicesRawData.annualRate ?: "0"
                    else -> "0"
                })
                csvRow[idx++] = ""; csvRow[idx] = ""

                csvPrinter.printRecord(csvRow)
            }
        }

        return count
    }

    // ──��──────────────────────────────────────────────────────────────────────────
    // Helpers
    // ─────────────────────────────────────────────────────────────────────────────

    /**
     * Look up an [AssetClassServiceMap] from the pre-loaded cache.
     * Tries the specific key (with productId) first, then falls back to the key without it.
     */
    private fun lookupAssetClassServiceData(
        cache: Map<String, AssetClassServiceMap>,
        customerNbr: String?,
        assetClass: String?,
        productId: String?,
        serviceNbr: String?
    ): AssetClassServiceMap? {
        if (customerNbr == null || assetClass == null || serviceNbr == null) return null
        return if (!productId.isNullOrBlank()) {
            cache["${customerNbr}_${assetClass}_${productId}_${serviceNbr}"]
                ?: cache["${customerNbr}_${assetClass}_${serviceNbr}"]
        } else {
            cache["${customerNbr}_${assetClass}_${serviceNbr}"]
        }
    }

    // ─────────────────────────────────────────────────────────────────────────────
    // Query builder
    // ─────────────────────────────────────────────────────────────────────────────

    private fun buildAddQuery(mcns: List<String>): jakarta.persistence.Query {
        val customerFilter = if (mcns.isNotEmpty()) {
            "AND cust.customer_nbr IN (${mcns.joinToString(",") { "'$it'" }})"
        } else ""

        val q = entityManager.createNativeQuery(
            """
            SELECT DISTINCT
                a.id              AS asset_id,
                a.item_instance,
                a.serial_nbr,
                a.product_id,
                a.country,
                cust.customer_nbr,
                site.ncr_site_id  AS site_id,
                a.asset_class,
                a.auto_moved,
                se.service_nbr,
                se.contract_id    AS contract_id,
                c.contract_nbr,
                c.contract_modifier,
                c.end_date        AS contract_end_date,
                se.nac_flag,
                se.subline_nbr    AS subline_nbr
            FROM suggested_entitlements se
            INNER JOIN assets    a    ON a.id    = se.asset_id
            INNER JOIN customers cust ON cust.id = a.customer_id
            INNER JOIN sites     site ON site.id = a.site_id
            LEFT  JOIN contracts c    ON c.id    = se.contract_id
            WHERE se.recommended_action = 'ADD'
              AND se.is_active  = true
              AND a.is_active   = true
              AND a.is_deleted  = false
              AND a.ib_status  != 'D'
              $customerFilter
            ORDER BY a.item_instance, se.service_nbr
            """.trimIndent()
        )

        q.unwrap(NativeQuery::class.java)
            .addScalar("asset_id",           String::class.java)
            .addScalar("item_instance",       String::class.java)
            .addScalar("serial_nbr",          String::class.java)
            .addScalar("product_id",          String::class.java)
            .addScalar("country",             String::class.java)
            .addScalar("customer_nbr",        String::class.java)
            .addScalar("site_id",             String::class.java)
            .addScalar("asset_class",         String::class.java)
            .addScalar("auto_moved",          java.lang.Boolean::class.java)
            .addScalar("service_nbr",         String::class.java)
            .addScalar("contract_id",         String::class.java)
            .addScalar("contract_nbr",        String::class.java)
            .addScalar("contract_modifier",   String::class.java)
            .addScalar("contract_end_date",   java.sql.Date::class.java)
            .addScalar("nac_flag",            java.lang.Boolean::class.java)
            .addScalar("subline_nbr",         String::class.java)

        return q
    }

    // ─────────────────────────────────────────────────────────────────────────────
    // Pre-load helpers
    // ─────────────────────────────────────────────────────────────────────────────

    private fun populateServiceCoverageMap(): Map<String, ServiceCoverage> =
        serviceCoverageRepository.findAll().associateBy { it.coverage }

    /**
     * Loads ALL active [AssetClassServiceMap] records into a flat lookup Map.
     *
     * Key variants stored per entry:
     *  - "custNbr_assetClass_productId_serviceNbr"  (when productId is present)
     *  - "custNbr_assetClass_serviceNbr"            (always, as fallback)
     */
    private fun prepareAssetClassServiceDataCache(): Map<String, AssetClassServiceMap> {
        val result = mutableMapOf<String, AssetClassServiceMap>()
        assetClassServiceMapRepository.findAll()
            .filter { it.isactive && !it.isdeleted && it.serviceId?.serviceNbr != null }
            .forEach { entry ->
                val svcNbr = entry.serviceId!!.serviceNbr!!
                if (!entry.productId.isNullOrBlank()) {
                    result["${entry.customerNbr}_${entry.assetClass}_${entry.productId}_$svcNbr"] = entry
                }
                // Always add the no-productId key as a fallback
                result.putIfAbsent("${entry.customerNbr}_${entry.assetClass}_$svcNbr", entry)
            }
        return result
    }

    private fun prepareCustomerAssetClassCache(): Map<String, Map<String, List<String>>> {
        val cacheMap = mutableMapOf<String, MutableMap<String, List<String>>>()

        val q = entityManager.createNativeQuery(
            """
            SELECT sm.customer_nbr,
                   sm.asset_class,
                   sm.product_id,
                   st.service_nbr
            FROM asset_class_service_map sm
            INNER JOIN service_types st ON st.id = sm.service_id
            WHERE sm.is_active  = true
              AND sm.is_deleted = false
            """.trimIndent()
        )
        q.unwrap(NativeQuery::class.java)
            .addScalar("customer_nbr", String::class.java)
            .addScalar("asset_class",  String::class.java)
            .addScalar("product_id",   String::class.java)
            .addScalar("service_nbr",  String::class.java)

        scrollableResults(q).use { results ->
            while (results.next()) {
                val r           = results.get() as Array<*>
                val customerNbr = r[0] as String
                val assetClass  = r[1] as String
                val productId   = r[2] as String?
                val serviceNbr  = r[3] as String

                val inner = cacheMap.getOrPut(customerNbr) { mutableMapOf() }
                val key   = if (!productId.isNullOrBlank()) "${assetClass}_${productId}" else assetClass
                val list  = inner[key]?.toMutableList() ?: mutableListOf()
                if (!list.contains(serviceNbr)) list.add(serviceNbr)
                inner[key] = list
            }
        }
        return cacheMap
    }

    private fun prepareWeekDayServiceCoverageArray(coverageWeekDay: ServiceCoverageWeekDay?): Array<String> =
        arrayOf(
            CsvUtils.escapeAndSanitizeCsvField(coverageWeekDay?.coverageStart ?: ""),
            CsvUtils.escapeAndSanitizeCsvField(coverageWeekDay?.coverageBreakStart ?: ""),
            CsvUtils.escapeAndSanitizeCsvField(coverageWeekDay?.coverageBreakEnd ?: ""),
            CsvUtils.escapeAndSanitizeCsvField(coverageWeekDay?.coverageEnd ?: ""),
            CsvUtils.escapeAndSanitizeCsvField(coverageWeekDay?.reactionTime ?: ""),
            CsvUtils.escapeAndSanitizeCsvField(coverageWeekDay?.resolutionTime ?: ""),
            CsvUtils.escapeAndSanitizeCsvField(coverageWeekDay?.reactionTimeCritical ?: ""),
            CsvUtils.escapeAndSanitizeCsvField(coverageWeekDay?.resolutionTimeCritical ?: ""),
            CsvUtils.escapeAndSanitizeCsvField(coverageWeekDay?.reactionTimeUrgent ?: ""),
            CsvUtils.escapeAndSanitizeCsvField(coverageWeekDay?.resolutionTimeUrgent ?: ""),
            CsvUtils.escapeAndSanitizeCsvField(coverageWeekDay?.reactionTimeNotUrgent ?: ""),
            CsvUtils.escapeAndSanitizeCsvField(coverageWeekDay?.resolutionTimeNotUrgent ?: ""),
            CsvUtils.escapeAndSanitizeCsvField(coverageWeekDay?.reactionTimeAppointment ?: ""),
            CsvUtils.escapeAndSanitizeCsvField(coverageWeekDay?.resolutionTimeAppointment ?: ""),
            CsvUtils.escapeAndSanitizeCsvField(coverageWeekDay?.reactionTimeExceptionA ?: ""),
            CsvUtils.escapeAndSanitizeCsvField(coverageWeekDay?.resolutionTimeExceptionA ?: ""),
            CsvUtils.escapeAndSanitizeCsvField(coverageWeekDay?.reactionTimeExceptionB ?: ""),
            CsvUtils.escapeAndSanitizeCsvField(coverageWeekDay?.resolutionTimeExceptionB ?: "")
        )
}
