package com.r3.ncr.api.service.export.macadd

import com.r3.ncr.api.enums.FileType
import com.r3.ncr.api.model.ServiceCoverage
import com.r3.ncr.api.model.ServiceCoverageWeekDay
import com.r3.ncr.api.model.enum.CoverageWeekDay
import com.r3.ncr.api.repository.AssetClassServiceMapRepository
import com.r3.ncr.api.repository.AssetServicesRawRepository
import com.r3.ncr.api.repository.ServiceCoverageRepository
import com.r3.ncr.api.repository.SuggestedEntitlementRepository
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

/**
 * MacAdd Bulk Exporter V2 implementation that fetches data from off-ledger database
 * focusing on suggested entitlements with ADD action.
 * 
 * This implementation queries:
 * - Suggested entitlements with ADD recommendation
 * - Assets, contracts, services from relational database
 * - Service coverage and asset class service mappings
 * - Asset services raw data for additional service information
 */
open class MacAddBulkExporterV2(
    private val entityManager: EntityManager,
    private val serviceCoverageRepository: ServiceCoverageRepository,
    private val assetClassServiceMapRepository: AssetClassServiceMapRepository,
    private val assetServicesRawRepository: AssetServicesRawRepository,
    private val fileUploadLogService: FileUploadLogService
) : MacAddBulkExporter() {

    private val logger: Logger = LoggerFactory.getLogger(this::class.java)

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

        /** Preload Initial Data **/
        logger.info("Preloading Initial Data")
        val preloadStartTime = System.currentTimeMillis()
        val serviceCoverageMap = populateServiceCoverageMap()
        val customerAssetClassServicesCache = prepareCustomerAssetClassCache()
        logger.info("Preloading Initial Data Complete. Time Taken(ms): ${System.currentTimeMillis() - preloadStartTime}")

        var recordCounter = 0

        macAddBulkFile.bufferedWriter().use { outBufferedWriter ->
            CSVPrinter(outBufferedWriter, CSVFormat.Builder.create().build()).use { csvPrinter ->
                csvPrinter.printRecord((1..macAddHeaderArray.size).toList())
                csvPrinter.printRecord("Add", "Date", LocalDateTime.now())
                csvPrinter.printRecord(*macAddHeaderArray)
                
                val headers = macAddHeaderArray.toList()
                val totalCols = headers.size

                // Query to fetch suggested entitlements with ADD action
                val query = buildAddQuery(mcns)
                
                logger.info("Executing add query to fetch services to add")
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
                        val assetClass = row[7] as String?
                        val autoMoved = row[8] as Boolean?
                        val serviceNbr = row[9] as String?
                        val contractId = row[10] as String?
                        val contractNbr = row[11] as String?
                        val contractModifier = row[12] as String?
                        val contractEndDateSql = row[13] as java.sql.Date?
                        val nacFlag = row[14] as Boolean?
                        
                        val contractEndDate: LocalDate? = contractEndDateSql?.toLocalDate()

                        // Skip NAC flagged services (use invalid contract)
                        val effectiveContractNbr = contractNbr ?: "-1"
                        val effectiveContractModifier = contractModifier ?: "-"

                        // Fetch additional service data from asset_services_raw
                        val assetServicesRawData = if (itemInstance != null && serviceNbr != null) {
                            assetServicesRawRepository.findByItemInstanceAndServiceNbr(itemInstance, serviceNbr)?.firstOrNull()
                        } else null

                        // Check if service is allowed for this asset class
                        val serviceList = customerAssetClassServicesCache[customerNbr]?.get(assetClass + "_" + productId)
                            ?: customerAssetClassServicesCache[customerNbr]?.get(assetClass)
                        
                        // Get asset class service data for coverage and rate information
                        val assetClassServiceData = if (productId != null && productId.isNotBlank()) {
                            assetClassServiceMapRepository.findByCustomerNbrAndAssetClassAndProductIdAndServiceNbr(
                                customerNbr ?: "",
                                assetClass ?: "",
                                productId,
                                serviceNbr ?: ""
                            )
                        } else {
                            assetClassServiceMapRepository.findByCustomerNbrAndAssetClassAndServiceNbr(
                                customerNbr ?: "",
                                assetClass ?: "",
                                serviceNbr ?: ""
                            )
                        }

                        // Check warranty services
                        val warrantyServices = if (itemInstance != null) {
                            assetServicesRawRepository.findWarrantyContractForAsset(setOf(itemInstance))
                        } else emptyList()
                        val warrantyServicesNbrs = warrantyServices.map { it.serviceNbr }
                        val isWarrantyServiceForAutoMoved = warrantyServicesNbrs.contains(serviceNbr) && (autoMoved == true)

                        // Proceed with record insertion only if service is valid
                        if (serviceList == null || serviceList.contains(serviceNbr) || assetClassServiceData != null || isWarrantyServiceForAutoMoved) {
                            
                            // Determine coverage name
                            val coverageName = when {
                                isWarrantyServiceForAutoMoved -> {
                                    if (assetServicesRawData?.coverageCode.isNullOrBlank()) "TBD" 
                                    else assetServicesRawData?.coverageCode ?: "TBD"
                                }
                                assetClassServiceData != null -> assetClassServiceData.coverage ?: ""
                                else -> "TBD"
                            }

                            // Determine service start date
                            val serviceStartDate = when {
                                warrantyServices.isEmpty() -> {
                                    assetServicesRawData?.updatedAt?.toLocalDate()?.format(dateFormatter)
                                        ?: LocalDate.now().format(dateFormatter)
                                }
                                assetClassServiceData != null && assetServicesRawData == null -> {
                                    // Service exists only in customer map
                                    val minStartDate = warrantyServices.mapNotNull { it.subLineStartDate }.minOrNull()
                                        ?: LocalDate.now()
                                    minStartDate.format(dateFormatter)
                                }
                                assetClassServiceData != null -> {
                                    // Service exists in both CFS and customer map
                                    assetServicesRawData?.updatedAt?.toLocalDate()?.format(dateFormatter)
                                        ?: LocalDate.now().format(dateFormatter)
                                }
                                else -> {
                                    // Service does not exist in customer map
                                    val minStartDate = warrantyServices.mapNotNull { it.subLineStartDate }.minOrNull()
                                        ?: LocalDate.now()
                                    if (assetServicesRawData?.contractCategory == ContractCategory.WARRANTY) {
                                        assetServicesRawData.updatedAt.toLocalDate().format(dateFormatter)
                                    } else {
                                        minStartDate.format(dateFormatter)
                                    }
                                }
                            }

                            val serviceCoverage = serviceCoverageMap[coverageName]
                            val weekDayCoverageMap = serviceCoverage?.serviceCoverageWeekDays?.associateBy(
                                { it.weekDay },
                                { it }
                            )

                            val csvRow = MutableList(totalCols) { "" }
                            var idx = 0
                            
                            csvRow[idx++] = (++recordCounter).toString() // Row #
                            csvRow[idx++] = "A" // Transaction Type
                            csvRow[idx++] = CsvUtils.escapeAndSanitizeCsvField(country) // Country Code
                            csvRow[idx++] = "L" // Add Level
                            csvRow[idx++] = CsvUtils.escapeAndSanitizeCsvField(customerNbr) // Customer Number
                            csvRow[idx++] = CsvUtils.escapeAndSanitizeCsvField(effectiveContractNbr) // Contract Number
                            csvRow[idx++] = CsvUtils.escapeAndSanitizeCsvField(effectiveContractModifier) // Modifier Number
                            csvRow[idx++] = "" // Service Line Number
                            csvRow[idx++] = CsvUtils.escapeAndSanitizeCsvField(serviceNbr) // Service Name
                            csvRow[idx++] = "" // PO Number
                            csvRow[idx++] = "" // Bill To Number
                            csvRow[idx++] = CsvUtils.escapeAndSanitizeCsvField(siteId) // Ship To
                            repeat(30) { csvRow[idx++] = "" }

                            csvRow[idx++] = "N" // Default Coverage *
                            csvRow[idx++] = CsvUtils.escapeAndSanitizeCsvField(coverageName) // Coverage Name
                            csvRow[idx++] = "" // Standardized Coverage Code
                            csvRow[idx++] = CsvUtils.escapeAndSanitizeCsvField(serviceCoverage?.description ?: "") // Coverage description
                            csvRow[idx++] = CsvUtils.escapeAndSanitizeCsvField(serviceCoverage?.ceMeet ?: "")
                            csvRow[idx++] = "" // Coverage Type
                            csvRow[idx++] = "" // Business Process * (original had blank and two blanks)
                            csvRow[idx++] = ""

                            val sundayArr = prepareWeekDayServiceCoverageArray(
                                weekDayCoverageMap?.get(CoverageWeekDay.Sunday)
                            )
                            sundayArr.forEach { csvRow[idx++] = CsvUtils.escapeAndSanitizeCsvField(it) }
                            val mondayArr = prepareWeekDayServiceCoverageArray(
                                weekDayCoverageMap?.get(CoverageWeekDay.Monday)
                            )
                            mondayArr.forEach { csvRow[idx++] = CsvUtils.escapeAndSanitizeCsvField(it) }
                            val tuesdayArr = prepareWeekDayServiceCoverageArray(
                                weekDayCoverageMap?.get(CoverageWeekDay.Tuesday)
                            )
                            tuesdayArr.forEach { csvRow[idx++] = CsvUtils.escapeAndSanitizeCsvField(it) }
                            val wednesdayArr = prepareWeekDayServiceCoverageArray(
                                weekDayCoverageMap?.get(CoverageWeekDay.Wednesday)
                            )
                            wednesdayArr.forEach { csvRow[idx++] = CsvUtils.escapeAndSanitizeCsvField(it) }
                            val thursdayArr = prepareWeekDayServiceCoverageArray(
                                weekDayCoverageMap?.get(CoverageWeekDay.Thursday)
                            )
                            thursdayArr.forEach { csvRow[idx++] = CsvUtils.escapeAndSanitizeCsvField(it) }
                            val fridayArr = prepareWeekDayServiceCoverageArray(
                                weekDayCoverageMap?.get(CoverageWeekDay.Friday)
                            )
                            fridayArr.forEach { csvRow[idx++] = CsvUtils.escapeAndSanitizeCsvField(it) }
                            val saturdayArr = prepareWeekDayServiceCoverageArray(
                                weekDayCoverageMap?.get(CoverageWeekDay.Saturday)
                            )
                            saturdayArr.forEach { csvRow[idx++] = CsvUtils.escapeAndSanitizeCsvField(it) }

                            csvRow[idx++] = CsvUtils.escapeAndSanitizeCsvField(
                                serviceCoverage?.serviceSeverity ?: ""
                            )
                            csvRow[idx++] = CsvUtils.escapeAndSanitizeCsvField(
                                serviceCoverage?.serviceNbdFlag ?: ""
                            )
                            csvRow[idx++] = CsvUtils.escapeAndSanitizeCsvField(
                                serviceCoverage?.serviceNbdResponseCritical ?: ""
                            )
                            csvRow[idx++] = CsvUtils.escapeAndSanitizeCsvField(
                                serviceCoverage?.serviceNbdResponseUrgent ?: ""
                            )
                            csvRow[idx++] = CsvUtils.escapeAndSanitizeCsvField(
                                serviceCoverage?.serviceNbdResponseNonUrgent ?: ""
                            )
                            csvRow[idx++] = CsvUtils.escapeAndSanitizeCsvField(
                                serviceCoverage?.serviceNbdResponseAppointment ?: ""
                            )
                            csvRow[idx++] = CsvUtils.escapeAndSanitizeCsvField(
                                serviceCoverage?.serviceNbdResponseExceptionA ?: ""
                            )
                            csvRow[idx++] = CsvUtils.escapeAndSanitizeCsvField(
                                serviceCoverage?.serviceNbdResponseExceptionB ?: ""
                            )
                            csvRow[idx++] = CsvUtils.escapeAndSanitizeCsvField(
                                serviceCoverage?.serviceNbdResolveCritical ?: ""
                            )
                            csvRow[idx++] = CsvUtils.escapeAndSanitizeCsvField(
                                serviceCoverage?.serviceNbdResolveUrgent ?: ""
                            )
                            csvRow[idx++] = CsvUtils.escapeAndSanitizeCsvField(
                                serviceCoverage?.serviceNbdResolveNonUrgent ?: ""
                            )
                            csvRow[idx++] = CsvUtils.escapeAndSanitizeCsvField(
                                serviceCoverage?.serviceNbdResolveAppointment ?: ""
                            )
                            csvRow[idx++] = CsvUtils.escapeAndSanitizeCsvField(
                                serviceCoverage?.serviceNbdResolveExceptionA ?: ""
                            )
                            csvRow[idx++] = CsvUtils.escapeAndSanitizeCsvField(
                                serviceCoverage?.serviceNbdResolveExceptionB ?: ""
                            )
                            csvRow[idx++] = CsvUtils.escapeAndSanitizeCsvField(
                                serviceCoverage?.holidayCoverage ?: ""
                            )
                            csvRow[idx++] = ""
                            csvRow[idx++] = ""
                            csvRow[idx++] = ""

                            csvRow[idx++] = "Product" // Covered Level *
                            csvRow[idx++] = CsvUtils.escapeAndSanitizeCsvField(productId) // Covered Name *
                            csvRow[idx++] = CsvUtils.escapeAndSanitizeCsvField(serialNbr ?: "") // Serial Number
                            csvRow[idx++] = CsvUtils.escapeAndSanitizeCsvField(itemInstance) // Item Instance Number
                            csvRow[idx++] = "" // PO Number
                            csvRow[idx++] = CsvUtils.escapeAndSanitizeCsvField(serviceStartDate) // Start/Updated Date
                            csvRow[idx++] = CsvUtils.escapeAndSanitizeCsvField(
                                if (effectiveContractNbr == "-1") "" 
                                else contractEndDate?.format(dateFormatter) ?: ""
                            ) // End Date
                            csvRow[idx++] = "Y" // Put Contract on QA Hold?
                            csvRow[idx++] = "Y" // Perform QA Check?
                            csvRow[idx++] = "N" // Put Contract on Hold?
                            csvRow[idx++] = "" // Hold Reason
                            csvRow[idx++] = "" // Suspend Credits
                            csvRow[idx++] = "Full Duration" // Renewal Type
                            repeat(13) { csvRow[idx++] = "" }

                            val quoteNbr = assetServicesRawData?.quoteNbr?.takeIf { it.isNotBlank() }
                                ?: assetClassServiceData?.quoteNbr
                            csvRow[idx++] = CsvUtils.escapeAndSanitizeCsvField(quoteNbr)
                            csvRow[idx++] = "" // Services OM Order/Line
                            csvRow[idx++] = "" // Invoice Text

                            val annualRate = when {
                                assetClassServiceData != null -> assetClassServiceData.annualRate?.toString() ?: ""
                                assetServicesRawData != null -> assetServicesRawData.annualRate ?: "0"
                                else -> "0"
                            }
                            csvRow[idx++] = CsvUtils.escapeAndSanitizeCsvField(annualRate)
                            csvRow[idx++] = "" // Results
                            csvRow[idx] = "" // Transaction Status

                            csvPrinter.printRecord(csvRow)

                            if (recordCounter % 100 == 0) {
                                csvPrinter.flush()
                                logger.info("Progress: $recordCounter records processed")
                            }
                        }

                        if (results.rowNumber % 50 == 0) {
                            fileUploadLogService.updateExecutionTime(fileIdentifier, startTs)
                        }
                    }
                }
                
                csvPrinter.flush()
            }
        }

        logger.info("MAC Add file processing stats[Total time(ms), recordCounter]: [${System.currentTimeMillis() - startTimeStamp}, $recordCounter]")
        return macAddBulkFile
    }

    /**
     * Build the native query to fetch services that should be added.
     * Queries suggested_entitlements with ADD action joined with assets, contracts, etc.
     */
    private fun buildAddQuery(mcns: List<String>): jakarta.persistence.Query {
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
                a.asset_class,
                a.auto_moved,
                se.service_nbr,
                se.contract_id,
                c.contract_nbr,
                c.contract_modifier,
                c.end_date as contract_end_date,
                se.nac_flag
            FROM suggested_entitlements se
            INNER JOIN assets a ON a.id = se.asset_id
            INNER JOIN customers cust ON cust.id = a.customer_id
            INNER JOIN sites site ON site.id = a.site_id
            LEFT JOIN contracts c ON c.id = se.contract_id
            WHERE se.recommended_action = 'ADD'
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
            .addScalar("asset_class", String::class.java)
            .addScalar("auto_moved", java.lang.Boolean::class.java)
            .addScalar("service_nbr", String::class.java)
            .addScalar("contract_id", String::class.java)
            .addScalar("contract_nbr", String::class.java)
            .addScalar("contract_modifier", String::class.java)
            .addScalar("contract_end_date", java.sql.Date::class.java)
            .addScalar("nac_flag", java.lang.Boolean::class.java)

        return q
    }

    private fun populateServiceCoverageMap(): Map<String, ServiceCoverage> {
        val serviceCoverageList = serviceCoverageRepository.findAll()
        return serviceCoverageList.associateBy({ it.coverage }, { it })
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
            WHERE sm.is_active = true 
              AND sm.is_deleted = false
            """.trimIndent()
        )
        q.unwrap(NativeQuery::class.java)
            .addScalar("customer_nbr", String::class.java)
            .addScalar("asset_class", String::class.java)
            .addScalar("product_id", String::class.java)
            .addScalar("service_nbr", String::class.java)

        scrollableResults(q).use { results ->
            while (results.next()) {
                val row = results.get() as Array<*>
                val customerNbr = row[0] as String
                val assetClass = row[1] as String
                val productId = row[2] as String?
                val serviceNbr = row[3] as String

                val assetClassServicesMap = cacheMap.getOrPut(customerNbr) { mutableMapOf() }
                
                // Create key with and without product ID
                val key = if (!productId.isNullOrBlank()) {
                    "${assetClass}_${productId}"
                } else {
                    assetClass
                }
                
                val existingServices = assetClassServicesMap[key]?.toMutableList() ?: mutableListOf()
                if (!existingServices.contains(serviceNbr)) {
                    existingServices.add(serviceNbr)
                }
                assetClassServicesMap[key] = existingServices
            }
        }
        return cacheMap
    }

    private fun prepareWeekDayServiceCoverageArray(coverageWeekDay: ServiceCoverageWeekDay?): Array<String> {
        return arrayOf(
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
}

