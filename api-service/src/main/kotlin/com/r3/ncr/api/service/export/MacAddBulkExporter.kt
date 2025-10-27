package com.r3.ncr.api.service.export

import com.r3.ncr.api.extensions.isNullOrEmpty
import com.r3.ncr.api.extensions.splitToList
import com.r3.ncr.api.model.ServiceCoverage
import com.r3.ncr.api.model.ServiceCoverageWeekDay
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
//import org.hibernate.type.LocalDateType
//import org.hibernate.type.StringType
import org.slf4j.Logger
import org.slf4j.LoggerFactory
import org.springframework.transaction.annotation.Transactional
import java.io.File
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import jakarta.persistence.EntityManager

abstract class MacAddBulkExporter : BaseBulkExporter() {

    protected val macAddHeaderArray = arrayOf(
        "Row #",
        "Transaction Type",
        "Country Code",
        "Add Level *",
        "Customer Number *",
        "Contract Number *",
        "Modifier Number *",
        "Service Line Number",
        "Service Name *",
        "PO Number",
        "Bill To Number",
        "Ship To *",
        "MDM Product Identifier",
        "MDM Solution Identifier",
        "Package ID",
        "SubPackage ID",
        "Line DFF5",
        "Line DFF6",
        "Line DFF7",
        "Line DFF8",
        "Line DFF9",
        "Line DFF10",
        "Line DFF11",
        "Service Term/Reason Code",
        "Line DFF14",
        "Line DFF15",
        "Contact Role",
        "Contact Name",
        "Contact Start Date",
        "Contact End Date",
        "",
        "Revenue Distribution 1",
        "",
        "Revenue Distribution 1 Percentage",
        "",
        "Revenue Distribution 2",
        "",
        "Revenue Distribution 2 Percentage",
        "Renewal Type",
        "Invoice Text",
        "Exempt",
        "Tax Code",
        "Default Coverage *",
        "Coverage Name",
        "Standardized Coverage Code",
        "Coverage Description ",
        "CE Meets",
        "Coverage Type",
        "Business Process *",
        "Legacy D1 Severity",
        "Coverage Start (Sunday) ",
        "Coverage Break Start (Sunday)",
        "Coverage Break End (Sunday)",
        "Coverage End (Sunday) ",
        "Reaction Time (Sunday) ",
        "Resolution Time (Sunday) ",
        "Reaction Time: 1Critical (Sunday) ",
        "Resolution Time: 1Critical (Sunday) ",
        "Reaction Time: 2Urgent (Sunday) ",
        "Resolution Time: 2Urgent (Sunday) ",
        "Reaction Time: 3Not Urgent (Sunday) ",
        "Resolution Time: 3Not Urgent (Sunday) ",
        "Reaction Time: 4Appointment (Sunday) ",
        "Resolution Time: 4Appointment (Sunday) ",
        "Reaction Time: ExceptionA (Sunday) ",
        "Resolution Time: ExceptionA (Sunday) ",
        "Reaction Time: ExceptionB (Sunday) ",
        "Resolution Time: ExceptionB (Sunday)",
        "Coverage Start (Monday)",
        "Coverage Break Start (Monday)",
        "Coverage Break End (Monday)",
        "Coverage End (Monday)",
        "Reaction Time (Monday) ",
        "Resolution Time (Monday) ",
        "Reaction Time: 1Critical (Monday) ",
        "Resolution Time: 1Critical (Monday) ",
        "Reaction Time: 2Urgent (Monday) ",
        "Resolution Time: 2Urgent (Monday) ",
        "Reaction Time: 3Not Urgent (Monday) ",
        "Resolution Time: 3Not Urgent (Monday) ",
        "Reaction Time: 4Appointment (Monday)",
        "Resolution Time: 4Appointment (Monday) ",
        "Reaction Time: ExceptionA (Monday) ",
        "Resolution Time: ExceptionA (Monday) ",
        "Reaction Time: ExceptionB (Monday)",
        "Resolution Time: ExceptionB (Monday)",
        "Coverage Start (Tuesday) ",
        "Coverage Break Start (Tuesday)",
        "Coverage Break End (Tuesday)",
        "Coverage End (Tuesday) ",
        "Reaction Time (Tuesday) ",
        "Resolution Time (Tuesday) ",
        "Reaction Time: 1Critical (Tuesday) ",
        "Resolution Time: 1Critical (Tuesday) ",
        "Reaction Time: 2Urgent (Tuesday) ",
        "Resolution Time: 2Urgent (Tuesday) ",
        "Reaction Time: 3Not Urgent (Tuesday) ",
        "Resolution Time: 3Not Urgent (Tuesday) ",
        "Reaction Time: 4Appointment (Tuesday) ",
        "Resolution Time: 4Appointment (Tuesday) ",
        "Reaction Time: ExceptionA (Tuesday)",
        "Resolution Time: ExceptionA (Tuesday) ",
        "Reaction Time: ExceptionB (Tuesday) ",
        "Resolution Time: ExceptionB (Tuesday)",
        "Coverage Start (Wednesday) ",
        "Coverage Break Start (Wednesday)",
        "Coverage Break End (Wednesday)",
        "Coverage End (Wednesday) ",
        "Reaction Time (Wednesday)",
        "Resolution Time (Wednesday)",
        "Reaction Time: 1Critical (Wednesday) ",
        "Resolution Time: 1Critical (Wednesday)",
        "Reaction Time: 2Urgent (Wednesday) ",
        "Resolution Time: 2Urgent (Wednesday) ",
        "Reaction Time: 3Not Urgent (Wednesday) ",
        "Resolution Time: 3Not Urgent (Wednesday) ",
        "Reaction Time: 4Appointment (Wednesday) ",
        "Resolution Time: 4Appointment (Wednesday) ",
        "Reaction Time: ExceptionA (Wednesday) ",
        "Resolution Time: ExceptionA (Wednesday) ",
        "Reaction Time: ExceptionB (Wednesday) ",
        "Resolution Time: ExceptionB (Wednesday)",
        "Coverage Start (Thursday) ",
        "Coverage Break Start (Thursday)",
        "Coverage Break End (Thursday)",
        "Coverage End (Thursday) ",
        "Reaction Time (Thursday) ",
        "Resolution Time (Thursday) ",
        "Reaction Time: 1Critical (Thursday) ",
        "Resolution Time: 1Critical (Thursday) ",
        "Reaction Time: 2Urgent (Thursday) ",
        "Resolution Time: 2Urgent (Thursday) ",
        "Reaction Time: 3Not Urgent (Thursday)",
        "Resolution Time: 3Not Urgent (Thursday) ",
        "Reaction Time: 4Appointment (Thursday) ",
        "Resolution Time: 4Appointment (Thursday) ",
        "Reaction Time: ExceptionA (Thursday)",
        "Resolution Time: ExceptionA (Thursday) ",
        "Reaction Time: ExceptionB (Thursday) ",
        "Resolution Time: ExceptionB (Thursday)",
        "Coverage Start (Friday) ",
        "Coverage Break Start (Friday)",
        "Coverage Break End (Friday)",
        "Coverage End (Friday) ",
        "Reaction Time (Friday) ",
        "Resolution Time (Friday) ",
        "Reaction Time: 1Critical (Friday) ",
        "Resolution Time: 1Critical (Friday) ",
        "Reaction Time: 2Urgent (Friday) ",
        "Resolution Time: 2Urgent (Friday) ",
        "Reaction Time: 3Not Urgent (Friday) ",
        "Resolution Time: 3Not Urgent (Friday) ",
        "Reaction Time: 4Appointment (Friday) ",
        "Resolution Time: 4Appointment (Friday) ",
        "Reaction Time: ExceptionA (Friday) ",
        "Resolution Time: ExceptionA (Friday) ",
        "Reaction Time: ExceptionB (Friday) ",
        "Resolution Time: ExceptionB (Friday)",
        "Coverage Start (Saturday) ",
        "Coverage Break Start (Saturday)",
        "Coverage Break End (Saturday)",
        "Coverage End (Saturday) ",
        "Reaction Time (Saturday) ",
        "Resolution Time (Saturday) ",
        "Reaction Time: 1Critical (Saturday) ",
        "Resolution Time: 1Critical (Saturday) ",
        "Reaction Time: 2Urgent (Saturday) ",
        "Resolution Time: 2Urgent (Saturday) ",
        "Reaction Time: 3Not Urgent (Saturday) ",
        "Resolution Time: 3Not Urgent (Saturday) ",
        "Reaction Time: 4Appointment (Saturday) ",
        "Resolution Time: 4Appointment (Saturday)",
        "Reaction Time: ExceptionA (Saturday) ",
        "Resolution Time: ExceptionA (Saturday) ",
        "Reaction Time: ExceptionB (Saturday) ",
        "Resolution Time: ExceptionB (Saturday)",
        "Severity *",
        "Next Business Day",
        "Service NBD Response Flag – 1Critical",
        "Service NBD Response Flag – 2Urgent",
        "Service NBD Response Flag – 3NonUrgent",
        "Service NBD Response Flag – 4Appointment",
        "Service NBD Response Flag – Exception-A",
        "Service NBD Response Flag – Exception-B",
        "Service NBD Resolve Flag - 1Critical",
        "Service NBD Resolve Flag - 2Urgent",
        "Service NBD Resolve Flag - 3Non Urgent",
        "Service NBD Resolve Flag - 4Appointment",
        "Service NBD Resolve Flag - Exception-A",
        "Service NBD Resolve Flag - Exception-B",
        "Holiday Coverage *",
        "Percent of Parts Covered",
        "Percent of Labor Covered",
        "Sub-Line Number",
        "Covered Level *",
        "Covered Name *",
        "Serial Number",
        "Item Instance Number",
        "PO Number",
        "Start Date *",
        "End Date *",
        "Put Contract on QA Hold?",
        "Perform QA Check?",
        "Put Contract on Hold?",
        "Hold Reason",
        "Suspend Credits",
        "Renewal Type",
        "SubLine DFF1",
        "SubLine DFF2",
        "SubLine DFF3",
        "SubLine DFF4",
        "SubLine DFF5",
        "SubLine DFF6",
        "SubLine DFF7",
        "SubLine DFF8",
        "SubLine DFF9",
        "SubLine DFF10",
        "SubLine DFF11",
        "SubLine DFF12",
        "SubLine Term/Reason Code",
        "Service Order ID *",
        "Services OM Order/Line",
        "Invoice Text",
        "Annual Net Price *",
        "Results",
        "Transaction Status"
    )
}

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
        var recordCounter = 0
        val invalidContract = ContractUniqueId(contractNbr = "-1", contractModifier = "-")
        macAddBulkFile.bufferedWriter().use { outBufferedWriter ->
            CSVPrinter(outBufferedWriter, CSVFormat.Builder.create().build()).use { csvPrinter ->
                csvPrinter.printRecord((1..macAddHeaderArray.size).toList())
                csvPrinter.printRecord("Add", "Date", LocalDateTime.now())
                csvPrinter.printRecord(*macAddHeaderArray)

                val assetsWithDuplicateServices = assetServicesRawRepository.findAssetItemInstancesWithDuplicateServices()
                var pageNumber = 1
                val pageSize = 100
                var count = 1
                do {
                    val serviceCoverageMap = populateServiceCoverageMap()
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

                    pageResult.states.filter { !assetsWithDuplicateServices.contains(it.state.data.itemInstanceNbr) && it.state.data.ibStatus != IBStatus.D }
                        .forEach { stateRef ->
                        val warrantyServices = assetServicesRawRepository.findWarrantyContractForAsset(stateRef.state.data.itemInstanceNbr)
                        val warrantyServicesNbrs = warrantyServices.map { it.serviceNbr }
                        val addedServices = stateRef.state.data.addedServices.distinct()

                        val assetState = stateRef.state.data.copy(
                            addedServices = addedServices,
                            contracts = if (stateRef.state.data.contracts.isNotEmpty()) stateRef.state.data.contracts else listOf(invalidContract)
                        )

                        val assetClassServiceMap =
                            assetState.customerId?.let { cachingService.getCustomerAssetClassServiceCache(assetState.customerId!!) }
                        if (assetState.contracts.isNotEmpty()) {
                            assetState.addedServices.forEach { service ->
                                val contractUniqueId = if(isNacEntitlement(assetState.assetId.toString(),service)){
                                    invalidContract
                                } else {
                                    getContractForService(assetState.assetId.toString(), service)
                                        ?: assetState.contracts.first()
                                }

                                val contractEndDate = if (contractUniqueId.contractNbr == "-1") {
                                    ""
                                } else {
                                    contractRepository.findByContractNbrAndContractModifier(
                                        contractUniqueId.contractNbr,
                                        contractUniqueId.contractModifier
                                    )?.endDate?.format(dateFormatter) ?: ""
                                }

                                val assetClassServiceData =
                                    if (assetState.productId != "" && assetClassServiceMap?.get(assetState.assetClass + "_" + assetState.productId + "_" + service) != null)
                                        assetClassServiceMap.get(assetState.assetClass + "_" + assetState.productId + "_" + service)
                                    else
                                        assetClassServiceMap?.get(assetState.assetClass + "_" + service)

                                val isWarrantyServiceForAutoMoved = warrantyServicesNbrs.contains(service) && assetState.autoMoved
                                //proceeding with record insertion only in cases where assetClassServiceData is not null
                                if(assetClassServiceData!=null || isWarrantyServiceForAutoMoved){
                                    val assetServicesRawData =
                                        assetServicesRawRepository.findByItemInstanceAndServiceNbr(
                                            assetState.itemInstanceNbr,
                                            service
                                        )?.firstOrNull()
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

    private fun getContractForService (assetId: String, service: String): ContractUniqueId? {
        val suggestedEntitlements = suggestedEntitlementRepository.findSuggestedServicesByAssetIdAndServiceNbr(assetId, service)
        if(suggestedEntitlements.isEmpty()) return null

        val suggestedEntitlement = suggestedEntitlements.first()
        if(suggestedEntitlement.contractId == null) return null
        val contract = contractRepository.findByContractId(suggestedEntitlement.contractId) ?: return null
        return ContractUniqueId(contract.contractNbr!!, contract.contractModifier!!)
    }

    /**
     * Checks if a NAC flag enabled for Service
     *
     * @param assetId
     * @param serviceNbr
     * @return
     */
    private fun isNacEntitlement(assetId: String, serviceNbr: String): Boolean {
        val suggestedEntitlements = suggestedEntitlementRepository.findSuggestedServicesByAssetId(assetId)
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