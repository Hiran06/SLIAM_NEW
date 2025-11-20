package com.r3.ncr.api.service.export.macadd

import com.r3.ncr.api.extensions.isNullOrEmpty
import com.r3.ncr.api.extensions.splitToList
import com.r3.ncr.api.model.Contract
import com.r3.ncr.api.model.ServiceCoverage
import com.r3.ncr.api.model.ServiceCoverageWeekDay
import com.r3.ncr.api.model.SuggestedEntitlement
import com.r3.ncr.api.model.enum.CoverageWeekDay
import com.r3.ncr.api.repository.*
import com.r3.ncr.api.service.support.CachingService
import com.r3.ncr.api.utils.CsvUtils
import com.r3.ncr.cordapp.schema.NcrSchemaV1
import com.r3.ncr.cordapp.states.asset.AssetState
import com.r3.ncr.cordapp.states.asset.ContractUniqueId
import com.r3.ncr.cordapp.states.asset.IBStatus
import com.r3.ncr.cordapp.states.contract.ContractCategory
import net.corda.client.rpc.CordaRPCConnection
import net.corda.core.node.services.vault.PageSpecification
import net.corda.core.node.services.vault.QueryCriteria
import net.corda.core.node.services.vault.Sort
import net.corda.core.node.services.vault.SortAttribute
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
import jakarta.persistence.EntityManager

open class MacAddBulkExporterImpl(
    private val ncrRpcConnection: CordaRPCConnection,
    private val cachingService: CachingService,
    private val serviceCoverageRepository: ServiceCoverageRepository,
    private val entitlementRepository: EntitlementRepository,
    private val contractRepository: ContractRepository,
    private val assetServicesRawRepository: AssetServicesRawRepository,
    private val suggestedEntitlementRepository: SuggestedEntitlementRepository
) : MacAddBulkExporter() {

    private val logger: Logger = LoggerFactory.getLogger(this::class.java)

    @Transactional
    override fun processExportFile(baseFileLocation: String, fileIdentifier: String): File {
        logger.info("Processing MacAddBulkExport")
        val startTimeStamp = System.currentTimeMillis()
        val dateFormatter = DateTimeFormatter.ofPattern("dd-MMM-yyyy")
        val macAddBulkFile = File(baseFileLocation, "MAC-ADD-$fileIdentifier.csv")
        macAddBulkFile.createNewFile()

        /** Preload Data **/
        val serviceCoverageMap = populateServiceCoverageMap()
        val assetsWithDuplicateServices = assetServicesRawRepository.findAssetItemInstancesWithDuplicateServices()
        val allActiveServices = assetServicesRawRepository.findAllActive()?: emptyList()
        val rawServicesByItem = allActiveServices.groupBy { it.itemInstance }
        val warrantyServicesMap = assetServicesRawRepository.findWarrantyContractForAllAsset().groupBy { it.itemInstance }
        val suggestedEntitlementsMap = suggestedEntitlementRepository.findAllSuggestedServices().groupBy { it.assetId }
        val allContract = contractRepository.findAllContracts()?: emptyList()
        val contractsById = allContract.groupBy { it.id!! }
        val contractsByNbrModifier = allContract.associateBy { Pair(it.contractNbr!!, it.contractModifier!!) }


        var recordCounter = 0
        val invalidContract = ContractUniqueId(contractNbr = "-1", contractModifier = "-")
        macAddBulkFile.bufferedWriter().use { outBufferedWriter ->
            CSVPrinter(outBufferedWriter, CSVFormat.Builder.create().build()).use { csvPrinter ->
                csvPrinter.printRecord((1..macAddHeaderArray.size).toList())
                csvPrinter.printRecord("Add", "Date", LocalDateTime.now())
                csvPrinter.printRecord(*macAddHeaderArray)

                var pageNumber = 1
                val pageSize = 5000
                var totalAvailable = Long.MAX_VALUE
                var count = 1  // TODO: Remove

                do {
                    val pageSpec = PageSpecification(pageNumber = pageNumber, pageSize = pageSize)
                    val pageResult = ncrRpcConnection.proxy.vaultQueryBy(
                        criteria = QueryCriteria.VaultQueryCriteria(),
                        paging = pageSpec,
                        contractStateType = AssetState::class.java,
                        sorting = Sort(
                            listOf(
                                Sort.SortColumn(
                                    sortAttribute = SortAttribute.Custom(
                                        NcrSchemaV1.PersistentAsset::class.java,
                                        NcrSchemaV1.PersistentAsset::contracts.name
                                    ), direction = Sort.Direction.ASC
                                )
                            )
                        )
                    )
                    if (totalAvailable == Long.MAX_VALUE) totalAvailable = pageResult.totalStatesAvailable

                    pageResult.states
                        .filter { !assetsWithDuplicateServices.contains(it.state.data.itemInstanceNbr) && it.state.data.ibStatus != IBStatus.D }
                        .forEach { stateRef ->
                            val state = stateRef.state.data
                            val addedServices = state.addedServices.distinct()
                            val assetState = state.copy(
                                addedServices = addedServices,
                                contracts = if (state.contracts.isNotEmpty()) state.contracts else listOf(ContractUniqueId(contractNbr = "-1", contractModifier = "-"))
                            )

                            val assetClassServiceMap =
                                assetState.customerId?.let { cachingService.getCustomerAssetClassServiceCache(assetState.customerId!!) }

                            val warrantyServices = warrantyServicesMap[assetState.itemInstanceNbr]?: emptyList()
                            val warrantyServicesNbrs = warrantyServices.map { it.serviceNbr }

                            if (assetState.contracts.isNotEmpty()) {
                                assetState.addedServices.forEach { service ->
                                    val suggestedEntitlements = suggestedEntitlementsMap[assetState.assetId.toString()]?: emptyList()
                                    val contractUniqueId = if(isNacEntitlement(service, suggestedEntitlements)){
                                        invalidContract
                                    } else {
                                        getContractForService(suggestedEntitlements, service, contractsById)
                                            ?: assetState.contracts.first()
                                    }

                                    val contractEndDate = if (contractUniqueId.contractNbr == "-1") {
                                        ""
                                    } else {
                                        contractsByNbrModifier[Pair(contractUniqueId.contractNbr, contractUniqueId.contractModifier)]?.endDate?.format(dateFormatter) ?: ""
                                    }

                                    val assetClassServiceData =
                                        if (assetState.productId != "" && assetClassServiceMap?.get(assetState.assetClass + "_" + assetState.productId + "_" + service) != null)
                                            assetClassServiceMap.get(assetState.assetClass + "_" + assetState.productId + "_" + service)
                                        else
                                            assetClassServiceMap?.get(assetState.assetClass + "_" + service)

                                    val isWarrantyServiceForAutoMoved = warrantyServicesNbrs.contains(service) && assetState.autoMoved
                                    //proceeding with record insertion only in cases where assetClassServiceData is not null
                                    if(assetClassServiceData!=null || isWarrantyServiceForAutoMoved){
                                        val assetServicesRawData = rawServicesByItem[assetState.itemInstanceNbr]?.firstOrNull { it.serviceNbr == service }
                                        val coverageName = if(isWarrantyServiceForAutoMoved){
                                            if(assetServicesRawData == null ) { "TBD" }
                                            else if(assetServicesRawData.coverageCode.isNullOrBlank()){ "TBD" }
                                            else{ assetServicesRawData.coverageCode }
                                        }else {
                                            if (assetClassServiceData == null) "TBD" else assetClassServiceData.coverage
                                                ?: ""
                                        }

                                        val serviceStartDate = if(warrantyServices.isEmpty()){
                                            assetServicesRawData?.updatedAt?.toLocalDate()?.format(dateFormatter)?:LocalDate.now().format(dateFormatter)
                                        }else{
                                            if(assetClassServiceData != null && assetServicesRawData == null){
                                                // Service Exists only in customer map
                                                val minStartDate = warrantyServices.mapNotNull { it.subLineStartDate }.min()?:LocalDate.now()
                                                minStartDate.format(dateFormatter)
                                            }else if(assetClassServiceData !=null){ // assetServicesRawData != null implicitly
                                                // Service exist both in cfs and customer map
                                                assetServicesRawData?.updatedAt?.toLocalDate()?.format(dateFormatter)?:LocalDate.now().format(dateFormatter)
                                            }else {
                                                // Service does not exist in customer map
                                                val minStartDate = warrantyServices.mapNotNull { it.subLineStartDate }.min() ?: LocalDate.now()
                                                if(assetServicesRawData?.contractCategory == ContractCategory.WARRANTY){
                                                    assetServicesRawData.updatedAt.toLocalDate()?.format(dateFormatter)?:LocalDate.now().format(dateFormatter)
                                                }else {
                                                    minStartDate.format(dateFormatter)
                                                }
                                            }
                                        }

                                        val serviceCoverage = serviceCoverageMap[coverageName]
                                        val weekDayCoverageMap =
                                            serviceCoverage?.serviceCoverageWeekDays?.associateBy({ it.weekDay }, { it })
                                        val recordExportedArray = arrayOf(
                                            (++recordCounter).toString(),  //Record counter
                                            "A", //Transaction Type - Add
                                            CsvUtils.escapeAndSanitizeCsvField(assetState.country), //Country
                                            "L", //Add Level
                                            CsvUtils.escapeAndSanitizeCsvField(assetState.customerId), //Customer nbr
                                            CsvUtils.escapeAndSanitizeCsvField(contractUniqueId.contractNbr), //Contract Nbr
                                            CsvUtils.escapeAndSanitizeCsvField(contractUniqueId.contractModifier), //Contract Modifier
                                            "", //Service Line Number
                                            CsvUtils.escapeAndSanitizeCsvField(service), //Service Name *,
                                            "", // PO Number
                                            "", // Bill To Number
                                            CsvUtils.escapeAndSanitizeCsvField(assetState.siteId.toString()) //Ship To
                                        )
                                            .plus(Array(30) { "" })
                                            .plus(
                                                arrayOf(
                                                    "N", //Default Coverage
                                                    CsvUtils.escapeAndSanitizeCsvField(coverageName), //Coverage Name
                                                    "", //Standardized Coverage Code
                                                    CsvUtils.escapeAndSanitizeCsvField(serviceCoverage?.description ?: ""), //Coverage description
                                                    CsvUtils.escapeAndSanitizeCsvField(serviceCoverage?.ceMeet ?: ""),
                                                    "", //Coverage Type
                                                    "",
                                                    ""
                                                )
                                            )
                                            .plus(prepareWeekDayServiceCoverageArray(weekDayCoverageMap?.get(CoverageWeekDay.Sunday)))
                                            .plus(prepareWeekDayServiceCoverageArray(weekDayCoverageMap?.get(CoverageWeekDay.Monday)))
                                            .plus(prepareWeekDayServiceCoverageArray(weekDayCoverageMap?.get(CoverageWeekDay.Tuesday)))
                                            .plus(prepareWeekDayServiceCoverageArray(weekDayCoverageMap?.get(CoverageWeekDay.Wednesday)))
                                            .plus(prepareWeekDayServiceCoverageArray(weekDayCoverageMap?.get(CoverageWeekDay.Thursday)))
                                            .plus(prepareWeekDayServiceCoverageArray(weekDayCoverageMap?.get(CoverageWeekDay.Friday)))
                                            .plus(prepareWeekDayServiceCoverageArray(weekDayCoverageMap?.get(CoverageWeekDay.Saturday)))
                                            .plus(
                                                arrayOf(
                                                    CsvUtils.escapeAndSanitizeCsvField(serviceCoverage?.serviceSeverity ?: ""),
                                                    CsvUtils.escapeAndSanitizeCsvField(serviceCoverage?.serviceNbdFlag ?: ""),
                                                    CsvUtils.escapeAndSanitizeCsvField(serviceCoverage?.serviceNbdResponseCritical ?: ""),
                                                    CsvUtils.escapeAndSanitizeCsvField(serviceCoverage?.serviceNbdResponseUrgent ?: ""),
                                                    CsvUtils.escapeAndSanitizeCsvField(serviceCoverage?.serviceNbdResponseNonUrgent ?: ""),
                                                    CsvUtils.escapeAndSanitizeCsvField(serviceCoverage?.serviceNbdResponseAppointment ?: ""),
                                                    CsvUtils.escapeAndSanitizeCsvField(serviceCoverage?.serviceNbdResponseExceptionA ?: ""),
                                                    CsvUtils.escapeAndSanitizeCsvField(serviceCoverage?.serviceNbdResponseExceptionB ?: ""),
                                                    CsvUtils.escapeAndSanitizeCsvField(serviceCoverage?.serviceNbdResolveCritical ?: ""),
                                                    CsvUtils.escapeAndSanitizeCsvField(serviceCoverage?.serviceNbdResolveUrgent ?: ""),
                                                    CsvUtils.escapeAndSanitizeCsvField(serviceCoverage?.serviceNbdResolveNonUrgent ?: ""),
                                                    CsvUtils.escapeAndSanitizeCsvField(serviceCoverage?.serviceNbdResolveAppointment ?: ""),
                                                    CsvUtils.escapeAndSanitizeCsvField(serviceCoverage?.serviceNbdResolveExceptionA ?: ""),
                                                    CsvUtils.escapeAndSanitizeCsvField(serviceCoverage?.serviceNbdResolveExceptionB ?: ""),
                                                    CsvUtils.escapeAndSanitizeCsvField(serviceCoverage?.holidayCoverage ?: ""),
                                                    "",
                                                    "",
                                                    ""
                                                )
                                            )
                                            .plus(
                                                arrayOf(
                                                    "Product", //Covered Level *
                                                    CsvUtils.escapeAndSanitizeCsvField(assetState.productId), //Covered Name *
                                                    CsvUtils.escapeAndSanitizeCsvField(assetState.serialNbr ?: ""), //Serial Number
                                                    CsvUtils.escapeAndSanitizeCsvField(assetState.itemInstanceNbr), //Item Instance Number,
                                                    "", //PO Number
                                                    CsvUtils.escapeAndSanitizeCsvField(serviceStartDate), // Updated Date
                                                    CsvUtils.escapeAndSanitizeCsvField(contractEndDate),
                                                    "Y", // Put Contract on QA Hold?
                                                    "Y", // Perform QA Check?
                                                    "N", // Put Contract on Hold?
                                                    "",  //Hold Reason
                                                    "", //Suspend Credits
                                                    "Full Duration" //Renewal Type5
                                                )
                                            )
                                            .plus(Array(13) { "" })
                                            .plus(
                                                arrayOf(
                                                    if(!assetServicesRawData?.quoteNbr.isNullOrEmpty()) CsvUtils.escapeAndSanitizeCsvField(assetServicesRawData?.quoteNbr)
                                                        else CsvUtils.escapeAndSanitizeCsvField(assetClassServiceData?.quoteNbr), //Service Order ID *
                                                    "", //Services OM Order/Line
                                                    "", //Invoice Text7
                                                    if(assetClassServiceData ==null) CsvUtils.escapeAndSanitizeCsvField(assetServicesRawData?.annualRate?:"0")
                                                    else CsvUtils.escapeAndSanitizeCsvField(assetClassServiceData.annualRate?.toString()?:""),
                                                    "", //Results
                                                    "" //Transaction Status
                                                )
                                            )

                                        csvPrinter.printRecord(*recordExportedArray)

                                        if (recordCounter % 50 == 0) {
                                            csvPrinter.flush()
                                        }
                                    }
                                }
                            }
                            csvPrinter.flush()
                            count++
                            logger.info("Progress: $count / ${pageResult.totalStatesAvailable}")
                        }
                        pageNumber++
                } while ((pageSpec.pageSize * (pageNumber - 1)) <= (pageResult.totalStatesAvailable))
            }
        }
        logger.info("MAC Add file processing stats[Total time(ms), recordCounter]: [" + (System.currentTimeMillis() - startTimeStamp) + ", $recordCounter]")
        return macAddBulkFile
    }

    private fun populateServiceCoverageMap(): Map<String, ServiceCoverage>{
        val serviceCoverageList = serviceCoverageRepository.findAll()
        return serviceCoverageList.associateBy( {it.coverage}, {it})
    }

    private fun <T> MutableCollection<T>.addUnique(elements: Collection<T>) {
        this.addAll(elements.filter { it !in this })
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

    private fun getServicesForAssetClass (assetClass: String, productId: String, customerNbr: String, excludeServices: List<String>): List<String> {
        val allServicesFromCMAP = cachingService.getCustomerAssetClassProductIdAllServiceCache(customerNbr)?: return emptyList()
        val mapRecordsWithPid = allServicesFromCMAP[assetClass + "_" + productId]?: emptyList()

        val mappedServices = if(mapRecordsWithPid.isEmpty()) {
            allServicesFromCMAP[assetClass]?.map {
                it.serviceNbr
            }
        }else{
            mapRecordsWithPid.map {
                it.serviceNbr
            }
        }
        return mappedServices?.minus(excludeServices.toSet()) ?: emptyList()
    }

    private fun getContractForService (assetSuggestedEntitlements: List<SuggestedEntitlement>, service: String, contractsById: Map<String, List<Contract>>): ContractUniqueId? {
        val suggestedEntitlements = assetSuggestedEntitlements.filter { it.serviceNbr == service }
        if(suggestedEntitlements.isEmpty()) return null

        val suggestedEntitlement = suggestedEntitlements.first()
        if(suggestedEntitlement.contractId == null) return null

        val contract = contractsById[suggestedEntitlement.contractId]?.first() ?: return null
        return ContractUniqueId(contract.contractNbr!!, contract.contractModifier!!)
    }

    /**
     * Checks if a NAC flag enabled for Service
     *
     * @param assetId
     * @param serviceNbr
     * @return
     */
    private fun isNacEntitlement(serviceNbr: String, suggestedEntitlements: List<SuggestedEntitlement>): Boolean {
        return suggestedEntitlements
            .any { it.isactive && it.nacFlag && it.serviceNbr == serviceNbr }
    }

}

open class StubMacAddBulkExporterImpl(
    private val entityManager: EntityManager
) : MacAddBulkExporter() {

    private val logger: Logger = LoggerFactory.getLogger(this::class.java)

    @Transactional
    override fun processExportFile(baseFileLocation: String, fileIdentifier: String): File {
        logger.info("Processing MacAddBulkExport")
        val startTimeStamp = System.currentTimeMillis()
        val macAddBulkFile = File(baseFileLocation, "MAC-ADD-$fileIdentifier.csv")
        macAddBulkFile.createNewFile()
        val customerAssetClassServicesCache = prepareCustomerAssetClassCache()
        var recordCounter = 0
        macAddBulkFile.bufferedWriter().use { outBufferedWriter ->
            CSVPrinter(outBufferedWriter, CSVFormat.Builder.create().build()).use { csvPrinter ->
                csvPrinter.printRecord((1..macAddHeaderArray.size).toList())
                csvPrinter.printRecord("Add", "Date", LocalDateTime.now())
                csvPrinter.printRecord(*macAddHeaderArray)

                val q = entityManager.createNativeQuery(
                    StringBuilder().append("select contract.contract_nbr, contract.contract_modifier, customer.customer_nbr, ")
                        .append("ast.item_instance, ast.asset_class, ast.serial_nbr, ast.product_id, ")
                        .append("serv.service_nbr, site.ncr_site_id, site.country, coat.end_date ")
                        .append("from contracts contract, contract_assets coat, assets ast, services serv, sites site, customers customer ")
                        .append("where contract.id = coat.contract_id ")
                        .append("AND coat.asset_id = ast.id AND serv.contract_id = contract.id ")
                        .append("AND customer.id = ast.customer_id AND site.id = ast.site_id ")
                        .append("GROUP BY contract.contract_nbr, contract.contract_modifier, customer.customer_nbr, ast.item_instance, ast.asset_class, ast.serial_nbr, ast.product_id,  serv.service_nbr, site.ncr_site_id, site.country, coat.end_date ")
                        .append("ORDER BY contract.contract_nbr, contract.contract_modifier, ast.item_instance, serv.service_nbr")
                        .toString()
                )

                q.unwrap(NativeQuery::class.java).addScalar("contract_nbr", String::class.java)
                    .addScalar("contract_modifier", String::class.java).addScalar("customer_nbr", String::class.java)
                    .addScalar("item_instance", String::class.java).addScalar("asset_class", String::class.java)
                    .addScalar("serial_nbr", String::class.java).addScalar("product_id", String::class.java)
                    .addScalar("service_nbr", String::class.java).addScalar("ncr_site_id", String::class.java)
                    .addScalar("country", String::class.java).addScalar("end_date", String::class.java)

                scrollableResults(q, 500).use { results ->
                    while (results.next()) {
                        val row = results.get() as Array<*>

                        val contractNbr = row[0] as String?
                        val contractModifier = row[1] as String?
                        val customerNbr = row[2] as String?
                        val itemInstance = row[3] as String?
                        val assetClass = row[4] as String?
                        val serialNbr = row[5] as String?
                        val productId = row[6] as String?
                        val serviceNbr = row[7] as String?
                        val ncrSiteId = row[8] as String?
                        val country = row[9] as String?
                        val endDateSql = row[10] as java.sql.Date?

                        val endDate: LocalDate? = endDateSql?.toLocalDate()

                        val serviceList = customerAssetClassServicesCache[customerNbr]?.get(assetClass)
                        if (serviceList.isNullOrEmpty() || serviceList!!.contains(serviceNbr)) {
                            val recordExportedArray = arrayOf<String>(
                                (++recordCounter).toString(),  //Record counter
                                "A", //Transaction Type - Add
                                "", //Country
                                "", //Add Level
                                customerNbr ?: "", contractNbr ?: "", contractModifier ?: "", "", // Service Line Number
                                serviceNbr ?: "", // Service Name
                                "", // PO Number
                                "", // Bill To Number
                                ncrSiteId ?: ""
                            ).plus(Array(184) { "" }).plus(arrayOf<String>(
                                serialNbr ?: "",     // Serial Number
                                itemInstance ?: "",  // Item Instance Number
                                "", //PO Number
                                "", // Start Date
                                endDate.let {
                                    DateTimeFormatter.ofPattern("dd-MMM-yy").format(it)
                                } ?: "")).plus(Array(26) { "" })

                            csvPrinter.printRecord(*recordExportedArray)
                        }

                        if (results.rowNumber % 50 == 0) {
                            csvPrinter.flush()
                        }
                    }
                }
            }
        }
        logger.info("MAC Add file processing stats[Total time(ms), recordCounter]: [" + (System.currentTimeMillis() - startTimeStamp) + ", $recordCounter]")
        return macAddBulkFile
    }

    private fun prepareCustomerAssetClassCache(): Map<String, Map<String, List<String>>> {
        val cacheMap = mutableMapOf<String, MutableMap<String, List<String>>>()

        val q = entityManager.createNativeQuery(
            "select sm.customer_nbr, sm.asset_class, string_agg(sm.service_id, ',') services " + "from asset_class_service_map sm " + "GROUP BY sm.customer_nbr, sm.asset_class "
        )
        q.unwrap(NativeQuery::class.java).addScalar("customer_nbr", String::class.java)
            .addScalar("asset_class", String::class.java).addScalar("services", String::class.java)

        scrollableResults(q).use { results ->
            while (results.next()) {
                val row = results.get() as Array<*>
                val customerNbr = row[0] as String
                val assetClass = row[1] as String
                val services = (row[0] as String).splitToList(",").distinct()
                val assetClassServicesMap = cacheMap[customerNbr] ?: mutableMapOf()
                assetClassServicesMap[assetClass] = services
                cacheMap[customerNbr] = assetClassServicesMap
            }
        }
        return cacheMap
    }
}