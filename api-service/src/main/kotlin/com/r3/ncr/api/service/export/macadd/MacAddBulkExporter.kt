//package com.r3.ncr.api.service.export.macadd
//
//import com.r3.ncr.api.enums.FileType
//import com.r3.ncr.api.extensions.isNullOrEmpty
//import com.r3.ncr.api.extensions.splitToList
//import com.r3.ncr.api.model.Contract
//import com.r3.ncr.api.model.ServiceCoverage
//import com.r3.ncr.api.model.ServiceCoverageWeekDay
//import com.r3.ncr.api.model.SuggestedEntitlement
//import com.r3.ncr.api.model.enum.CoverageWeekDay
//import com.r3.ncr.api.repository.*
//import com.r3.ncr.api.service.FileUploadLogService
//import com.r3.ncr.api.service.support.CachingService
//import com.r3.ncr.api.utils.CsvUtils
//import com.r3.ncr.cordapp.schema.NcrSchemaV1
//import com.r3.ncr.cordapp.states.asset.AssetState
//import com.r3.ncr.cordapp.states.asset.ContractUniqueId
//import com.r3.ncr.cordapp.states.asset.IBStatus
//import com.r3.ncr.cordapp.states.contract.ContractCategory
//import net.corda.client.rpc.CordaRPCConnection
//import org.apache.commons.csv.CSVFormat
//import org.apache.commons.csv.CSVPrinter
//import org.hibernate.query.NativeQuery
//import org.slf4j.Logger
//import org.slf4j.LoggerFactory
//import org.springframework.transaction.annotation.Transactional
//import java.io.File
//import java.time.LocalDate
//import java.time.LocalDateTime
//import java.time.format.DateTimeFormatter
//import jakarta.persistence.EntityManager
//import net.corda.core.node.services.vault.*
//
//open class MacAddBulkExporterImpl(
//    private val ncrRpcConnection: CordaRPCConnection,
//    private val cachingService: CachingService,
//    private val serviceCoverageRepository: ServiceCoverageRepository,
//    private val contractRepository: ContractRepository,
//    private val assetServicesRawRepository: AssetServicesRawRepository,
//    private val suggestedEntitlementRepository: SuggestedEntitlementRepository,
//    private val fileUploadLogService: FileUploadLogService
//) : MacAddBulkExporter() {
//
//    private val logger: Logger = LoggerFactory.getLogger(this::class.java)
//
//    @Transactional
//    override fun processExportFile(baseFileLocation: String, fileIdentifier: String, mcns: List<String>, startTs: Long, fileType: FileType): File {
//        logger.info("Processing MacAddBulkExport")
//        val startTimeStamp = System.currentTimeMillis()
//        val dateFormatter = DateTimeFormatter.ofPattern("dd-MMM-yyyy")
//        val macAddBulkFile = File(baseFileLocation, "MAC-ADD-$fileIdentifier.csv")
//        macAddBulkFile.createNewFile()
//
//        /** Preload Initial Data **/
//        logger.info("Preloading Initial Data")
//        //val serviceCoverageMap = populateServiceCoverageMap()
//        val assetsWithDuplicateServices = assetServicesRawRepository.findAssetItemInstancesWithDuplicateServices()
//        val allContract = contractRepository.findAllContracts()?: emptyList()
//        val contractsById = allContract.groupBy { it.id!! }
//        val contractsByNbrModifier = allContract.associateBy { Pair(it.contractNbr!!, it.contractModifier!!) }
//        logger.info("Preloading Initial Data Complete. Time Taken(ms): ${System.currentTimeMillis() - startTimeStamp}")
//
//
//        var recordCounter = 0
//        val invalidContract = ContractUniqueId(contractNbr = "-1", contractModifier = "-")
//        macAddBulkFile.bufferedWriter().use { outBufferedWriter ->
//            CSVPrinter(outBufferedWriter, CSVFormat.Builder.create().build()).use { csvPrinter ->
//                csvPrinter.printRecord((1..macAddHeaderArray.size).toList())
//                csvPrinter.printRecord("Add", "Date", LocalDateTime.now())
//                csvPrinter.printRecord(*macAddHeaderArray)
//                val headers = macAddHeaderArray.toList()
//                val totalCols = headers.size
//
//                val itemInstances = mutableSetOf<String>()
//                val assetIds = mutableSetOf<String>()
//                var pageNumber = 1
//                val pageSize = 2000
//                var count = 1
//
//                do {
//                    val pageSpec = PageSpecification(pageNumber = pageNumber, pageSize = pageSize)
//                    logger.info("Fetching Assets from Ledger")
//                    val fetchAssetTS = System.currentTimeMillis()
//                    val pageResult = ncrRpcConnection.proxy.vaultQueryBy(
//                        criteria = QueryCriteria.VaultCustomQueryCriteria(
//                            builder { NcrSchemaV1.PersistentAsset::customerId.`in`(mcns) }
//                        ),
//                        paging = pageSpec,
//                        contractStateType = AssetState::class.java,
//                        sorting = Sort(
//                            listOf(
//                                Sort.SortColumn(
//                                    sortAttribute = SortAttribute.Custom(
//                                        NcrSchemaV1.PersistentAsset::class.java,
//                                        NcrSchemaV1.PersistentAsset::contracts.name
//                                    ), direction = Sort.Direction.ASC
//                                )
//                            )
//                        )
//                    )
//                    logger.info("Fetching Assets Complete. Time Taken(ms): ${System.currentTimeMillis() - fetchAssetTS}")
//
//                    logger.info("Preloading Data")
//                    val preloadStartTimeStamp = System.currentTimeMillis()
//                    itemInstances.clear()
//                    assetIds.clear()
//                    pageResult.states
//                        .filter { !assetsWithDuplicateServices.contains(it.state.data.itemInstanceNbr) && it.state.data.ibStatus != IBStatus.D }
//                        .forEach { stateRef ->
//                            val state = stateRef.state.data
//                            itemInstances.add(state.itemInstanceNbr)
//                            assetIds.add(state.assetId.toString())
//                        }
//
//                    val allActiveServices = assetServicesRawRepository.findByItemInstances(itemInstances)?: emptyList()
//                    val rawServicesByItemInstance = allActiveServices.groupBy { it.itemInstance }
//                    val warrantyServicesMap = assetServicesRawRepository.findWarrantyContractForAsset(itemInstances).groupBy { it.itemInstance }
//                    val suggestedEntitlementsMap = suggestedEntitlementRepository.findSuggestedServicesByAssetIds(assetIds).groupBy { it.assetId }
//                    logger.info("Preloading Data Complete. Time Taken(ms): ${System.currentTimeMillis() - preloadStartTimeStamp}")
//
////                    pageResult.states
////                        .filter { !assetsWithDuplicateServices.contains(it.state.data.itemInstanceNbr) && it.state.data.ibStatus != IBStatus.D }
////                        .forEach { stateRef ->
////                            val state = stateRef.state.data
////                            val addedServices = state.addedServices.distinct()
////                            if(addedServices.isNotEmpty()) {
////                                val assetState = state.copy(
////                                    addedServices = addedServices,
////                                    contracts = if (state.contracts.isNotEmpty()) state.contracts else listOf(
////                                        ContractUniqueId(contractNbr = "-1", contractModifier = "-")
////                                    )
////                                )
////
////                                val assetClassServiceMap =
////                                    assetState.customerId?.let {
////                                        cachingService.getCustomerAssetClassServiceCache(
////                                            assetState.customerId!!
////                                        )
////                                    }
////
////                                val warrantyServices = warrantyServicesMap[assetState.itemInstanceNbr] ?: emptyList()
////                                val warrantyServicesNbrs = warrantyServices.map { it.serviceNbr }
////
////                                if (assetState.contracts.isNotEmpty()) {
////                                    assetState.addedServices.forEach { service ->
////                                        val suggestedEntitlements =
////                                            suggestedEntitlementsMap[assetState.assetId.toString()] ?: emptyList()
////                                        val contractUniqueId = if (isNacEntitlement(service, suggestedEntitlements)) {
////                                            invalidContract
////                                        } else {
////                                            getContractForService(suggestedEntitlements, service, contractsById)
////                                                ?: assetState.contracts.first()
////                                        }
////
////                                        val contractEndDate = if (contractUniqueId.contractNbr == "-1") {
////                                            ""
////                                        } else {
////                                            contractsByNbrModifier[Pair(
////                                                contractUniqueId.contractNbr,
////                                                contractUniqueId.contractModifier
////                                            )]?.endDate?.format(dateFormatter) ?: ""
////                                        }
////
////                                        val assetClassServiceData =
////                                            if (assetState.productId != "" && assetClassServiceMap?.get(assetState.assetClass + "_" + assetState.productId + "_" + service) != null)
////                                                assetClassServiceMap.get(assetState.assetClass + "_" + assetState.productId + "_" + service)
////                                            else
////                                                assetClassServiceMap?.get(assetState.assetClass + "_" + service)
////
////                                        val isWarrantyServiceForAutoMoved =
////                                            warrantyServicesNbrs.contains(service) && assetState.autoMoved
////                                        //proceeding with record insertion only in cases where assetClassServiceData is not null
////                                        if (assetClassServiceData != null || isWarrantyServiceForAutoMoved) {
////                                            val assetServicesRawData =
////                                                rawServicesByItemInstance[assetState.itemInstanceNbr]?.firstOrNull { it.serviceNbr == service }
////                                            val coverageName = if (isWarrantyServiceForAutoMoved) {
////                                                if (assetServicesRawData == null) {
////                                                    "TBD"
////                                                } else if (assetServicesRawData.coverageCode.isNullOrBlank()) {
////                                                    "TBD"
////                                                } else {
////                                                    assetServicesRawData.coverageCode
////                                                }
////                                            } else {
////                                                if (assetClassServiceData == null) "TBD" else assetClassServiceData.coverage
////                                                    ?: ""
////                                            }
////
////                                            val serviceStartDate = if (warrantyServices.isEmpty()) {
////                                                assetServicesRawData?.updatedAt?.toLocalDate()?.format(dateFormatter)
////                                                    ?: LocalDate.now().format(dateFormatter)
////                                            } else {
////                                                if (assetClassServiceData != null && assetServicesRawData == null) {
////                                                    // Service Exists only in customer map
////                                                    val minStartDate =
////                                                        warrantyServices.mapNotNull { it.subLineStartDate }.min()
////                                                            ?: LocalDate.now()
////                                                    minStartDate.format(dateFormatter)
////                                                } else if (assetClassServiceData != null) { // assetServicesRawData != null implicitly
////                                                    // Service exist both in cfs and customer map
////                                                    assetServicesRawData?.updatedAt?.toLocalDate()
////                                                        ?.format(dateFormatter) ?: LocalDate.now().format(dateFormatter)
////                                                } else {
////                                                    // Service does not exist in customer map
////                                                    val minStartDate =
////                                                        warrantyServices.mapNotNull { it.subLineStartDate }.min()
////                                                            ?: LocalDate.now()
////                                                    if (assetServicesRawData?.contractCategory == ContractCategory.WARRANTY) {
////                                                        assetServicesRawData.updatedAt.toLocalDate()
////                                                            ?.format(dateFormatter) ?: LocalDate.now()
////                                                            .format(dateFormatter)
////                                                    } else {
////                                                        minStartDate.format(dateFormatter)
////                                                    }
////                                                }
////                                            }
////
////                                            val serviceCoverage = serviceCoverageMap[coverageName]
////                                            val weekDayCoverageMap =
////                                                serviceCoverage?.serviceCoverageWeekDays?.associateBy(
////                                                    { it.weekDay },
////                                                    { it })
////
////                                            val row = MutableList(totalCols) { "" }
////                                            var idx = 0
////                                            row[idx++] = (++recordCounter).toString() // Row #
////                                            row[idx++] = "A" // Transaction Type
////                                            row[idx++] = CsvUtils.escapeAndSanitizeCsvField(assetState.country) // Country Code
////                                            row[idx++] = "L" // Add Level
////                                            row[idx++] = CsvUtils.escapeAndSanitizeCsvField(assetState.customerId) // Customer Number
////                                            row[idx++] = CsvUtils.escapeAndSanitizeCsvField(contractUniqueId.contractNbr) // Contract Number
////                                            row[idx++] = CsvUtils.escapeAndSanitizeCsvField(contractUniqueId.contractModifier) // Modifier Number
////                                            row[idx++] = "" // Service Line Number
////                                            row[idx++] = CsvUtils.escapeAndSanitizeCsvField(service) // Service Name
////                                            row[idx++] = "" // PO Number
////                                            row[idx++] = "" // Bill To Number
////                                            row[idx++] = CsvUtils.escapeAndSanitizeCsvField(assetState.siteId.toString()) // Ship To
////                                            repeat(30) { row[idx++] = "" }
////
////                                            row[idx++] = "N" // Default Coverage *
////                                            row[idx++] = CsvUtils.escapeAndSanitizeCsvField(coverageName) // Coverage Name
////                                            row[idx++] = "" // Standardized Coverage Code
////                                            row[idx++] = CsvUtils.escapeAndSanitizeCsvField(serviceCoverage?.description ?: "") // Coverage description
////                                            row[idx++] = CsvUtils.escapeAndSanitizeCsvField(serviceCoverage?.ceMeet ?: "")
////                                            row[idx++] = "" // Coverage Type
////                                            row[idx++] = "" // Business Process * (original had blank and two blanks)
////                                            row[idx++] = ""
////
////                                            val sundayArr = prepareWeekDayServiceCoverageArray(
////                                                weekDayCoverageMap?.get(CoverageWeekDay.Sunday)
////                                            )
////                                            sundayArr.forEach { row[idx++] = CsvUtils.escapeAndSanitizeCsvField(it) }
////                                            val mondayArr = prepareWeekDayServiceCoverageArray(
////                                                weekDayCoverageMap?.get(CoverageWeekDay.Monday)
////                                            )
////                                            mondayArr.forEach { row[idx++] = CsvUtils.escapeAndSanitizeCsvField(it) }
////                                            val tuesdayArr = prepareWeekDayServiceCoverageArray(
////                                                weekDayCoverageMap?.get(CoverageWeekDay.Tuesday)
////                                            )
////                                            tuesdayArr.forEach { row[idx++] = CsvUtils.escapeAndSanitizeCsvField(it) }
////                                            val wednesdayArr = prepareWeekDayServiceCoverageArray(
////                                                weekDayCoverageMap?.get(CoverageWeekDay.Wednesday)
////                                            )
////                                            wednesdayArr.forEach { row[idx++] = CsvUtils.escapeAndSanitizeCsvField(it) }
////                                            val thursdayArr = prepareWeekDayServiceCoverageArray(
////                                                weekDayCoverageMap?.get(CoverageWeekDay.Thursday)
////                                            )
////                                            thursdayArr.forEach { row[idx++] = CsvUtils.escapeAndSanitizeCsvField(it) }
////                                            val fridayArr = prepareWeekDayServiceCoverageArray(
////                                                weekDayCoverageMap?.get(CoverageWeekDay.Friday)
////                                            )
////                                            fridayArr.forEach { row[idx++] = CsvUtils.escapeAndSanitizeCsvField(it) }
////                                            val saturdayArr = prepareWeekDayServiceCoverageArray(
////                                                weekDayCoverageMap?.get(CoverageWeekDay.Saturday)
////                                            )
////                                            saturdayArr.forEach { row[idx++] = CsvUtils.escapeAndSanitizeCsvField(it) }
////
////                                            row[idx++] = CsvUtils.escapeAndSanitizeCsvField(
////                                                serviceCoverage?.serviceSeverity ?: ""
////                                            )
////                                            row[idx++] = CsvUtils.escapeAndSanitizeCsvField(
////                                                serviceCoverage?.serviceNbdFlag ?: ""
////                                            )
////                                            row[idx++] = CsvUtils.escapeAndSanitizeCsvField(
////                                                serviceCoverage?.serviceNbdResponseCritical ?: ""
////                                            )
////                                            row[idx++] = CsvUtils.escapeAndSanitizeCsvField(
////                                                serviceCoverage?.serviceNbdResponseUrgent ?: ""
////                                            )
////                                            row[idx++] = CsvUtils.escapeAndSanitizeCsvField(
////                                                serviceCoverage?.serviceNbdResponseNonUrgent ?: ""
////                                            )
////                                            row[idx++] = CsvUtils.escapeAndSanitizeCsvField(
////                                                serviceCoverage?.serviceNbdResponseAppointment ?: ""
////                                            )
////                                            row[idx++] = CsvUtils.escapeAndSanitizeCsvField(
////                                                serviceCoverage?.serviceNbdResponseExceptionA ?: ""
////                                            )
////                                            row[idx++] = CsvUtils.escapeAndSanitizeCsvField(
////                                                serviceCoverage?.serviceNbdResponseExceptionB ?: ""
////                                            )
////                                            row[idx++] = CsvUtils.escapeAndSanitizeCsvField(
////                                                serviceCoverage?.serviceNbdResolveCritical ?: ""
////                                            )
////                                            row[idx++] = CsvUtils.escapeAndSanitizeCsvField(
////                                                serviceCoverage?.serviceNbdResolveUrgent ?: ""
////                                            )
////                                            row[idx++] = CsvUtils.escapeAndSanitizeCsvField(
////                                                serviceCoverage?.serviceNbdResolveNonUrgent ?: ""
////                                            )
////                                            row[idx++] = CsvUtils.escapeAndSanitizeCsvField(
////                                                serviceCoverage?.serviceNbdResolveAppointment ?: ""
////                                            )
////                                            row[idx++] = CsvUtils.escapeAndSanitizeCsvField(
////                                                serviceCoverage?.serviceNbdResolveExceptionA ?: ""
////                                            )
////                                            row[idx++] = CsvUtils.escapeAndSanitizeCsvField(
////                                                serviceCoverage?.serviceNbdResolveExceptionB ?: ""
////                                            )
////                                            row[idx++] = CsvUtils.escapeAndSanitizeCsvField(
////                                                serviceCoverage?.holidayCoverage ?: ""
////                                            )
////                                            row[idx++] = ""
////                                            row[idx++] = ""
////                                            row[idx++] = ""
////
////
////                                            row[idx++] = "Product" // Covered Level *
////                                            row[idx++] =
////                                                CsvUtils.escapeAndSanitizeCsvField(assetState.productId) // Covered Name *
////                                            row[idx++] = CsvUtils.escapeAndSanitizeCsvField(
////                                                assetState.serialNbr ?: ""
////                                            ) // Serial Number
////                                            row[idx++] =
////                                                CsvUtils.escapeAndSanitizeCsvField(assetState.itemInstanceNbr) // Item Instance Number
////                                            row[idx++] = "" // PO Number
////                                            row[idx++] =
////                                                CsvUtils.escapeAndSanitizeCsvField(serviceStartDate) // Start/Updated Date
////                                            row[idx++] = CsvUtils.escapeAndSanitizeCsvField(contractEndDate) // End Date
////                                            row[idx++] = "Y" // Put Contract on QA Hold?
////                                            row[idx++] = "Y" // Perform QA Check?
////                                            row[idx++] = "N" // Put Contract on Hold?
////                                            row[idx++] = "" // Hold Reason
////                                            row[idx++] = "" // Suspend Credits
////                                            row[idx++] = "Full Duration" // Renewal Type5
////                                            repeat(13) { row[idx++] = "" }
////
////                                            val quoteNbr =
////                                                if (!assetServicesRawData?.quoteNbr.isNullOrEmpty()) assetServicesRawData?.quoteNbr else {
////                                                    assetClassServiceData?.quoteNbr
////                                                }
////                                            row[idx++] = CsvUtils.escapeAndSanitizeCsvField(quoteNbr)
////                                            row[idx++] = "" // Services OM Order/Line
////                                            row[idx++] = "" // Invoice Text
////
////                                            val annualRate = if (assetClassServiceData == null) {
////                                                assetServicesRawData?.annualRate ?: "0"
////                                            } else {
////                                                assetClassServiceData.annualRate?.toString() ?: ""
////                                            }
////
////                                            row[idx++] = CsvUtils.escapeAndSanitizeCsvField(annualRate)
////                                            row[idx++] = "" // Results
////                                            row[idx++] = "" // Transaction Status
////
////                                            csvPrinter.printRecord(row)
////
////                                            if (recordCounter % 100 == 0) {
////                                                csvPrinter.flush()
////                                                logger.info("Progress: $count / ${pageResult.totalStatesAvailable}")
////                                            }
////                                        }
////                                    }
////                                }
////                            }
////                            csvPrinter.flush()
////                            count++
////                        }
////                        pageNumber++
////                        fileUploadLogService.updateExecutionTime(fileIdentifier, startTs)
////
////                } while ((pageSpec.pageSize * (pageNumber - 1)) <= (pageResult.totalStatesAvailable))
//            }
//        }
//        logger.info("MAC Add file processing stats[Total time(ms), recordCounter]: [" + (System.currentTimeMillis() - startTimeStamp) + ", $recordCounter]")
//        return macAddBulkFile
//    }
//
//    private fun populateServiceCoverageMap(): Map<String, ServiceCoverage>{
//        val serviceCoverageList = serviceCoverageRepository.findAll()
//        return serviceCoverageList.associateBy( {it.coverage}, {it})
//    }
//
//    private fun <T> MutableCollection<T>.addUnique(elements: Collection<T>) {
//        this.addAll(elements.filter { it !in this })
//    }
//
//    private fun prepareWeekDayServiceCoverageArray(coverageWeekDay: ServiceCoverageWeekDay?): Array<String> {
//        return arrayOf(
//            CsvUtils.escapeAndSanitizeCsvField(coverageWeekDay?.coverageStart ?: ""),
//            CsvUtils.escapeAndSanitizeCsvField(coverageWeekDay?.coverageBreakStart ?: ""),
//            CsvUtils.escapeAndSanitizeCsvField(coverageWeekDay?.coverageBreakEnd ?: ""),
//            CsvUtils.escapeAndSanitizeCsvField(coverageWeekDay?.coverageEnd ?: ""),
//            CsvUtils.escapeAndSanitizeCsvField(coverageWeekDay?.reactionTime ?: ""),
//            CsvUtils.escapeAndSanitizeCsvField(coverageWeekDay?.resolutionTime ?: ""),
//            CsvUtils.escapeAndSanitizeCsvField(coverageWeekDay?.reactionTimeCritical ?: ""),
//            CsvUtils.escapeAndSanitizeCsvField(coverageWeekDay?.resolutionTimeCritical ?: ""),
//            CsvUtils.escapeAndSanitizeCsvField(coverageWeekDay?.reactionTimeUrgent ?: ""),
//            CsvUtils.escapeAndSanitizeCsvField(coverageWeekDay?.resolutionTimeUrgent ?: ""),
//            CsvUtils.escapeAndSanitizeCsvField(coverageWeekDay?.reactionTimeNotUrgent ?: ""),
//            CsvUtils.escapeAndSanitizeCsvField(coverageWeekDay?.resolutionTimeNotUrgent ?: ""),
//            CsvUtils.escapeAndSanitizeCsvField(coverageWeekDay?.reactionTimeAppointment ?: ""),
//            CsvUtils.escapeAndSanitizeCsvField(coverageWeekDay?.resolutionTimeAppointment ?: ""),
//            CsvUtils.escapeAndSanitizeCsvField(coverageWeekDay?.reactionTimeExceptionA ?: ""),
//            CsvUtils.escapeAndSanitizeCsvField(coverageWeekDay?.resolutionTimeExceptionA ?: ""),
//            CsvUtils.escapeAndSanitizeCsvField(coverageWeekDay?.reactionTimeExceptionB ?: ""),
//            CsvUtils.escapeAndSanitizeCsvField(coverageWeekDay?.resolutionTimeExceptionB ?: "")
//        )
//    }
//
//    private fun getServicesForAssetClass (assetClass: String, productId: String, customerNbr: String, excludeServices: List<String>): List<String> {
//        val allServicesFromCMAP = cachingService.getCustomerAssetClassProductIdAllServiceCache(customerNbr)?: return emptyList()
//        val mapRecordsWithPid = allServicesFromCMAP[assetClass + "_" + productId]?: emptyList()
//
//        val mappedServices = if(mapRecordsWithPid.isEmpty()) {
//            allServicesFromCMAP[assetClass]?.map {
//                it.serviceNbr
//            }
//        }else{
//            mapRecordsWithPid.map {
//                it.serviceNbr
//            }
//        }
//        return mappedServices?.minus(excludeServices.toSet()) ?: emptyList()
//    }
//
//    private fun getContractForService (assetSuggestedEntitlements: List<SuggestedEntitlement>, service: String, contractsById: Map<String, List<Contract>>): ContractUniqueId? {
//        val suggestedEntitlements = assetSuggestedEntitlements.filter { it.serviceNbr == service }
//        if(suggestedEntitlements.isEmpty()) return null
//
//        val suggestedEntitlement = suggestedEntitlements.first()
//        if(suggestedEntitlement.contractId == null) return null
//
//        val contract = contractsById[suggestedEntitlement.contractId]?.first() ?: return null
//        return ContractUniqueId(contract.contractNbr!!, contract.contractModifier!!)
//    }
//
//    /**
//     * Checks if a NAC flag enabled for Service
//     *
//     * @param assetId
//     * @param serviceNbr
//     * @return
//     */
//    private fun isNacEntitlement(serviceNbr: String, suggestedEntitlements: List<SuggestedEntitlement>): Boolean {
//        return suggestedEntitlements
//            .any { it.isactive && it.nacFlag && it.serviceNbr == serviceNbr }
//    }
//
//}
//
//open class StubMacAddBulkExporterImpl(
//    private val entityManager: EntityManager
//) : MacAddBulkExporter() {
//
//    private val logger: Logger = LoggerFactory.getLogger(this::class.java)
//
//    @Transactional
//    override fun processExportFile(baseFileLocation: String, fileIdentifier: String, mcns: List<String>, startTs: Long, fileType: FileType): File {
//        logger.info("Processing MacAddBulkExport")
//        val startTimeStamp = System.currentTimeMillis()
//        val macAddBulkFile = File(baseFileLocation, "MAC-ADD-$fileIdentifier.csv")
//        macAddBulkFile.createNewFile()
//        val customerAssetClassServicesCache = prepareCustomerAssetClassCache()
//        var recordCounter = 0
//        macAddBulkFile.bufferedWriter().use { outBufferedWriter ->
//            CSVPrinter(outBufferedWriter, CSVFormat.Builder.create().build()).use { csvPrinter ->
//                csvPrinter.printRecord((1..macAddHeaderArray.size).toList())
//                csvPrinter.printRecord("Add", "Date", LocalDateTime.now())
//                csvPrinter.printRecord(*macAddHeaderArray)
//
//                val q = entityManager.createNativeQuery(
//                    StringBuilder().append("select contract.contract_nbr, contract.contract_modifier, customer.customer_nbr, ")
//                        .append("ast.item_instance, ast.asset_class, ast.serial_nbr, ast.product_id, ")
//                        .append("serv.service_nbr, site.ncr_site_id, site.country, coat.end_date ")
//                        .append("from contracts contract, contract_assets coat, assets ast, services serv, sites site, customers customer ")
//                        .append("where contract.id = coat.contract_id ")
//                        .append("AND coat.asset_id = ast.id AND serv.contract_id = contract.id ")
//                        .append("AND customer.id = ast.customer_id AND site.id = ast.site_id ")
//                        .append("GROUP BY contract.contract_nbr, contract.contract_modifier, customer.customer_nbr, ast.item_instance, ast.asset_class, ast.serial_nbr, ast.product_id,  serv.service_nbr, site.ncr_site_id, site.country, coat.end_date ")
//                        .append("ORDER BY contract.contract_nbr, contract.contract_modifier, ast.item_instance, serv.service_nbr")
//                        .toString()
//                )
//
//                q.unwrap(NativeQuery::class.java).addScalar("contract_nbr", String::class.java)
//                    .addScalar("contract_modifier", String::class.java).addScalar("customer_nbr", String::class.java)
//                    .addScalar("item_instance", String::class.java).addScalar("asset_class", String::class.java)
//                    .addScalar("serial_nbr", String::class.java).addScalar("product_id", String::class.java)
//                    .addScalar("service_nbr", String::class.java).addScalar("ncr_site_id", String::class.java)
//                    .addScalar("country", String::class.java).addScalar("end_date", String::class.java)
//
//                scrollableResults(q, 500).use { results ->
//                    while (results.next()) {
//                        val row = results.get() as Array<*>
//
//                        val contractNbr = row[0] as String?
//                        val contractModifier = row[1] as String?
//                        val customerNbr = row[2] as String?
//                        val itemInstance = row[3] as String?
//                        val assetClass = row[4] as String?
//                        val serialNbr = row[5] as String?
//                        val productId = row[6] as String?
//                        val serviceNbr = row[7] as String?
//                        val ncrSiteId = row[8] as String?
//                        val country = row[9] as String?
//                        val endDateSql = row[10] as java.sql.Date?
//
//                        val endDate: LocalDate? = endDateSql?.toLocalDate()
//
//                        val serviceList = customerAssetClassServicesCache[customerNbr]?.get(assetClass)
//                        if (serviceList.isNullOrEmpty() || serviceList!!.contains(serviceNbr)) {
//                            val recordExportedArray = arrayOf<String>(
//                                (++recordCounter).toString(),  //Record counter
//                                "A", //Transaction Type - Add
//                                "", //Country
//                                "", //Add Level
//                                customerNbr ?: "", contractNbr ?: "", contractModifier ?: "", "", // Service Line Number
//                                serviceNbr ?: "", // Service Name
//                                "", // PO Number
//                                "", // Bill To Number
//                                ncrSiteId ?: ""
//                            ).plus(Array(184) { "" }).plus(arrayOf<String>(
//                                serialNbr ?: "",     // Serial Number
//                                itemInstance ?: "",  // Item Instance Number
//                                "", //PO Number
//                                "", // Start Date
//                                endDate.let {
//                                    DateTimeFormatter.ofPattern("dd-MMM-yy").format(it)
//                                } ?: "")).plus(Array(26) { "" })
//
//                            csvPrinter.printRecord(*recordExportedArray)
//                        }
//
//                        if (results.rowNumber % 50 == 0) {
//                            csvPrinter.flush()
//                        }
//                    }
//                }
//            }
//        }
//        logger.info("MAC Add file processing stats[Total time(ms), recordCounter]: [" + (System.currentTimeMillis() - startTimeStamp) + ", $recordCounter]")
//        return macAddBulkFile
//    }
//
//    private fun prepareCustomerAssetClassCache(): Map<String, Map<String, List<String>>> {
//        val cacheMap = mutableMapOf<String, MutableMap<String, List<String>>>()
//
//        val q = entityManager.createNativeQuery(
//            "select sm.customer_nbr, sm.asset_class, string_agg(sm.service_id, ',') services " + "from asset_class_service_map sm " + "GROUP BY sm.customer_nbr, sm.asset_class "
//        )
//        q.unwrap(NativeQuery::class.java).addScalar("customer_nbr", String::class.java)
//            .addScalar("asset_class", String::class.java).addScalar("services", String::class.java)
//
//        scrollableResults(q).use { results ->
//            while (results.next()) {
//                val row = results.get() as Array<*>
//                val customerNbr = row[0] as String
//                val assetClass = row[1] as String
//                val services = (row[0] as String).splitToList(",").distinct()
//                val assetClassServicesMap = cacheMap[customerNbr] ?: mutableMapOf()
//                assetClassServicesMap[assetClass] = services
//                cacheMap[customerNbr] = assetClassServicesMap
//            }
//        }
//        return cacheMap
//    }
//}