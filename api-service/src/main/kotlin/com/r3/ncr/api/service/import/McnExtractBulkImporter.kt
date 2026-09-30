package com.r3.ncr.api.service.import

import com.r3.ncr.api.dto.ImportExecutionResponse
import com.r3.ncr.api.enums.FileUploadStatus
import com.r3.ncr.api.exception.RecordValidationFailedException
import com.r3.ncr.api.extensions.*
import com.r3.ncr.api.model.*
import com.r3.ncr.api.model.enum.AccountSiteStatus
import com.r3.ncr.api.repository.*
import com.r3.ncr.api.service.ContractService
import com.r3.ncr.api.service.import.ImportFieldValidation.*
import com.r3.ncr.api.service.import.McnExtractBulkImporter.MCNHeaders.*
import com.r3.ncr.api.service.import.data.ContractRecord
import com.r3.ncr.api.service.import.data.toAssetServicesRawModel
import com.r3.ncr.api.service.import.data.toModel
import com.r3.ncr.api.service.support.CachingService
import com.r3.ncr.api.utils.CsvUtils
import com.r3.ncr.cordapp.states.ServiceCategory
import com.r3.ncr.cordapp.states.asset.AssetServiceStatus
import com.r3.ncr.cordapp.states.asset.IBStatus
import com.r3.ncr.cordapp.states.contract.ContractCategory
import com.r3.ncr.cordapp.states.contract.ContractStatus
import org.apache.commons.csv.CSVFormat
import org.apache.commons.csv.CSVParser
import org.apache.commons.csv.CSVPrinter
import org.apache.commons.csv.CSVRecord
import org.slf4j.Logger
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Value
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.stereotype.Component
import java.io.File
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.util.*

@Component
open class McnExtractBulkImporter(
    private val fileUploadLogRepository: FileUploadLogRepository,
    private val contractService: ContractService,
    private val contractRepository: ContractRepository,
    private val customerRepository: CustomerRepository,
    private val contractAssetsRepository: ContractAssetsRepository,
    private val assetRepository: AssetRepository,
    private val assetServicesRawRepository: AssetServicesRawRepository,
    private val cachingService: CachingService,
    private val coverageRepository: ServiceCoverageRepository,
    private val suggestedEntitlementRepository: SuggestedEntitlementRepository
) : BaseBulkImporter() {
    private val logger: Logger = LoggerFactory.getLogger(this::class.java)

    private enum class ExecutionStatus(val value: String) {
        INSERTED("Record Accepted"),
        UPDATE("Record Updated"),
        FAILED("Record Fail"),
        SKIPPED("Record Skipped")
    }

    @Value("\${uploads-dir}")
    private val uploadDir = "uploads"

    private enum class MCNHeaders {
        SelectionCheck, HeaderFlexField1, HeaderFlexField2, HeaderAgreementStartDate, HeaderAgreementEndDate, HeaderHoldReason, HeaderContractSubType, HeaderAgreementID, HeaderNewForNewDuration, HeaderGSACODE, HeaderFinalPriceModifier, HeaderMigrationContractNumber, HeaderTerminationReasonApproval, HeaderOfferPortfolio, InvoiceZeroAmounts, HeaderSuspendCredits, HeaderCountryCode, HeaderContractCategory, HeaderContractNumber, HeaderContractModifier, HeaderStartDate, HeaderEndDate, HeaderExtendedAmount, HeaderCurrency, HeaderStatus, HeaderShortDescription, HeaderCustomerNumber, HeaderCustomerName, HeaderContactRole, HeaderContactName, HeaderBillTo, HeaderPriceList, HeaderPaymentTerms, HeaderInvoicingRule, HeaderBillingPeriod, HeaderBillingStreamDuration, HeaderBillingStreamPeriod, HeaderOffset, HeaderTransactionType, HeaderARInterfaced, HeaderHoldBilling, HeaderPONumber, HeaderConversionRateType, IsHeaderTaxExempt, HeaderRenewalProcess, HeaderRenewalPricingMethod, HeaderRenewalRenewUpTo, HeaderRenewalMarkUp, HeaderTerminationDate, HeaderDateRenewed, HeaderContractGroup, HeaderDescription, HeaderComments, ServiceTerminationDate, ServicePackageId, ServiceSubPackageId, ServiceLevelFlexField6, ServiceLevelFlexField7, ServiceLevelFlexField8, ServiceLevelFlexField9, ServiceLevelFlexField10, ServiceLevelFlexField11, ServiceLevelFlexField12, ServiceLevelFlexField14, ServiceLevelFlexField15, ServiceTerminationReasonApproval, ServiceLineNumber, ServiceType, IsServiceExempt, ServiceNameNbr, ServiceLineRefPO, ServiceBillTo, ServiceShipTo, ServiceShipToName, ServiceShipToAddress, ServiceCity, Routing, ReverseLogistics, SourcingLocation, ServiceState, ServiceZip, ServiceStoreNumber, ServiceCustomerContactRole, ServiceCustomerContactName, ServiceInvoiceText, ServiceStatus, ServiceStartDate, ServiceEndDate, ServiceRenewalType, ServiceRevenueDistribution1, ServicePercent1, ServiceRevenueDistribution2, ServicePercent2, MDMProductIdentifier, MDMProductDescription, MDMSolutionIdentifier, MDMSolutionDescription, SubLineDescriptiveFlexField1, SubLineDescriptiveFlexField2, SubLineDescriptiveFlexField3, SubLineDescriptiveFlexField4, SubLineWarrantyExpirationReasonCode, SubLineDescriptiveFlexField6, SubLineDescriptiveFlexField7, SubLineDescriptiveFlexField8, SubLineDescriptiveFlexField9, ServicedQuantity, SubLineDescriptiveFlexField11, SubLineDescriptiveFlexField12, SubLineTerminationReasonApproval, SubLineServiceOrderID, SubLineServicesOMOrderLine, SubLineNumber, SubLineCoveredLevel, SubLinePreviousProductID, SubLineNameProductId, SubLineStatus, SubLinePreviousSerialNumber, SubLineSerialNumber, SubLineDescription, SubLineItemInstanceNumber, SubLineIBProductStatus, SubLineExternalReferenceNumber, SubLineInstalledAtInIB, SubLineWOTQuoteNumber, SubLineSalesOrderNumber, SubLineSPOTIDFromIB, SubLineSecurityRiskFromIB, SubLineServiceTagFromIB, SubLinePONumber, SubLineStartDate, SubLineEndDate, SubLineTerminationDate, SubLineRenewalType, SubLineInvoiceText, SubLineMoveToSite, SubLineMoveToCustomer, SubLineMoveToDate, SubLinePreviousCustomerNumber, SubLinePreviousSiteNumber, SubLineUnitPrice, SubLineSubtotal, ServiceTaxStatus, ServiceTaxCode, SubLineInvoicingRule, SubLineAccountingRule, SubLineBillFrom1, SubLineBillTo1, SubLineInterfaceDate1, SubLineAmount1, SubLineBillFrom2, SubLineBillTo2, SubLineInterfaceDate2, SubLineAmount2, SubLineBillFrom3, SubLineBillTo3, SubLineInterfaceDate3, SubLineAmount3, SubLineBillFrom4, SubLineBillTo4, SubLineInterfaceDate4, SubLineAmount4, SubLineBillFrom5, SubLineBillTo5, SubLineInterfaceDate5, SubLineAmount5, SubLineBillFrom6, SubLineBillTo6, SubLineInterfaceDate6, SubLineAmount6, SubLineBillFrom7, SubLineBillTo7, SubLineInterfaceDate7, SubLineAmount7, SubLineBillFrom8, SubLineBillTo8, SubLineInterfaceDate8, SubLineAmount8, SubLineBillFrom9, SubLineBillTo9, SubLineInterfaceDate9, SubLineAmount9, SubLineBillFrom10, SubLineBillTo10, SubLineInterfaceDate10, SubLineAmount10, SubLineBillFrom11, SubLineBillTo11, SubLineInterfaceDate11, SubLineAmount11, SubLineBillFrom12, SubLineBillTo12, SubLineInterfaceDate12, SubLineAmount12, SoftwareKey, SoftwareKeyEffectiveDate, SoftwareKeyExpirationDate, EntitlementExpirationDate, RQSID, ESDLFlag, MediaType, LicenseModel, LicenseStartDate, LicenseEndDate, CITVendor, MDMProductIdentifier1, MDMProductDescriptionX, MDMSolutionIdentifierX, MDMSolutionDescriptionX, CRBReferenceNumber, CLEID, IBPackageID, IBSubpackageID, PriceChangeReasonCode, PriceChangeDateQLID, CoverageCode
    }

    override fun processImportFile(
        modifiedBy: String, importFile: File, summaryFile: File, fileId: String,isFullUpload: Boolean
    ): ImportExecutionResponse? {
        var successCount = 0
        var failedCount = 0
        val startTimeStamp = LocalDateTime.now()

        var previousContractIdentifier: String? = null
        var currentContractIdentifier: String?
        val contractAssets = mutableSetOf<ContractAssets>()
        val contractEntitlements = mutableSetOf<Entitlement>()
        var contract: Contract? = null
        val assetEntitlementsMap: MutableMap<String, MutableSet<Entitlement>> = HashMap()
        val assetsProcessed: MutableSet<String> = mutableSetOf()
        val assetItemInstances: MutableSet<String> = mutableSetOf()
        val coverageSet = coverageRepository.findAll().map { it.coverage }.toMutableSet()

        validateImportFileLocation(uploadDir, importFile)
        val isIncrementalLoad = assetServicesRawRepository.count() > 0

        importFile.bufferedReader().use { inBufferedReader ->
            summaryFile.bufferedWriter().use { outBufferedWriter ->
                prepareSummaryHeader(inBufferedReader, outBufferedWriter, 1) //To Skip Source Headers & write

                CSVParser(
                    inBufferedReader, CSVFormat.Builder.create().setHeader(MCNHeaders::class.java).build()
                ).use { csvParser ->
                    CSVPrinter(outBufferedWriter, CSVFormat.Builder.create().build()).use { csvPrinter ->

                        for (csvRecord in csvParser) {
                            if(isResetRequested) return null

                            var executionStatus = ExecutionStatus.FAILED
                            var isUpdate = false
                            var isSkipped = false
                            val executionSummary = StringBuilder()
                            try {
                                val contractRecord = createContractRecord(csvRecord)

                                currentContractIdentifier = "${contractRecord.contractNbr}-${contractRecord.contractModifier}"
                                if (validateRecord(contractRecord)) {
                                    if (previousContractIdentifier == null || previousContractIdentifier != currentContractIdentifier) {
                                        persistContractAndCleanupContractSpace(
                                            contractAssets, contractEntitlements, contract, assetEntitlementsMap, assetItemInstances, isIncrementalLoad
                                        )
                                        previousContractIdentifier = currentContractIdentifier
                                        contract = getContract(contractRecord, fileId, modifiedBy)
                                    }

                                    if((!contractRecord.coverageCode.isNullOrBlank()) && (!coverageSet.contains(contractRecord.coverageCode))){
                                       executionSummary.append("Warning: Coverage Code ${contractRecord.coverageCode} does not exist. ")
                                    }

                                    if (isExistingCFSLine(contractRecord)) {
                                        isUpdate = true
                                        val changes = getChanges(contractRecord)
                                        if(changes.first){
                                            assetItemInstances.add(contractRecord.subLineItemInstanceNbr!!)
                                            executionStatus = ExecutionStatus.UPDATE
                                            executionSummary.append(changes.second)
                                        }else{
                                            executionStatus = ExecutionStatus.SKIPPED
                                            isSkipped = true
                                        }
                                    }else{
                                        assetItemInstances.add(contractRecord.subLineItemInstanceNbr!!)
                                    }

                                    if(!isSkipped) {
                                        //Individual Record Processing Starts Here
                                        val asset =
                                            findAsset(contractRecord, !isUpdate, assetItemInstances).copy(
                                                autoUpdated = false
                                            )
                                        assetRepository.resetAutoUpdated(asset.id!!, asset.itemInstance!!)
                                        asset.site?.let { assetSite ->
                                            if (assetSite.ncrSiteId != contractRecord.subLineInstalledSiteNbr) {
                                                logger.debug("Asset [InstanceNbr- ${contractRecord.subLineItemInstanceNbr}] current Location/Site(${assetSite.ncrSiteId}) different than Site[${contractRecord.subLineInstalledSiteNbr}] in MCN extract")
                                                executionSummary.append(" Info: Asset[${contractRecord.subLineItemInstanceNbr}]] existing InstalledSite(${assetSite.ncrSiteId}) differs ${contractRecord.subLineInstalledSiteNbr}")
                                            }
                                        }

                                        val entitlementStatus = determineServiceStatus(
                                            contractRecord.subLineStatus!!,
                                            contractRecord.subLineStartDate,
                                            contractRecord.subLineEndDate!!
                                        )
                                        logger.debug("subLineStatus: ${contractRecord.subLineStatus} subLineStartDate: ${contractRecord.subLineStartDate} subLineEndDate: ${contractRecord.subLineEndDate}")
                                        logger.debug("determined entitlementStatus is: {}", entitlementStatus)

                                        if(entitlementStatus == com.r3.ncr.api.model.enum.ServiceStatus.ACTIVE || isUpdate){
                                            saveRawData(contractRecord, contract!!.status, entitlementStatus)

                                            val entitlement = Entitlement(
                                                subLineNbr = contractRecord.subLineNbr,
                                                serviceNbr = contractRecord.serviceNbr,
                                                serviceCategory = if (contractRecord.category == ContractCategory.WARRANTY) ServiceCategory.WARRANTY else ServiceCategory.SERVICE,
                                                serviceStatus = entitlementStatus,
                                                isactive = entitlementStatus == com.r3.ncr.api.model.enum.ServiceStatus.ACTIVE,
                                                createdBy = modifiedBy,
                                                updatedBy = modifiedBy,
                                                terminationDate = if (!contractRecord.serviceTerminationDate.isNullOrBlank()) contractRecord.serviceTerminationDate.toLocalDateTime()
                                                    .toLocalDate() else null
                                            )

                                            // Populate Asset Entitlements Map
                                            val entitlements = if (assetsProcessed.contains(asset.id)) {
                                                assetEntitlementsMap[contractRecord.subLineItemInstanceNbr]
                                                    //?: asset.entitlements
                                            } else {
                                                assetsProcessed.add(asset.id)
                                                mutableSetOf()
                                            }

//                                            val existing = entitlements.filter {
//                                                it.serviceNbr == entitlement.serviceNbr
//                                            }
//                                            if (existing.isNotEmpty()) {
//                                                entitlements.remove(existing.first())
//                                            }
//                                            entitlements.add(entitlement)
//                                            assetEntitlementsMap[asset.itemInstance!!] = entitlements


                                            // Populate Contract Asset and Contract Entitlements
                                            contractEntitlements.add(entitlement)
                                            contractAssets.add(
                                                ContractAssets(
                                                    assetId = asset.id,
                                                    itemInstanceNbr = asset.itemInstance,
                                                    status = enumValueOfOrNull(
                                                        entitlementStatus.name,
                                                        AssetServiceStatus.OTHER
                                                    ),
                                                    endDate = contractRecord.subLineEndDate?.toLocalDateTime()
                                                        ?.toLocalDate(),
                                                    fileId = fileId,
                                                    recent = true,
                                                    isactive = true
                                                )
                                            )
                                        }
                                    }

                                    if(!isUpdate) {
                                        executionStatus = ExecutionStatus.INSERTED
                                    }
                                    successCount++
                                }
                                val totalCount = successCount + failedCount
                                if (totalCount % 200 == 0) {
                                    fileUploadLogRepository.updateProgressStatus(
                                        fileId = fileId,
                                        progressStatus = FileUploadStatus.InProgress,
                                        successCount = successCount,
                                        failedCount = failedCount,
                                        executionTime = Duration.between(startTimeStamp, LocalDateTime.now()).toMillis()
                                    )
                                    logger.info("Total $totalCount Record processed successCount: $successCount failedCount: $failedCount")
                                }
                            }
                            catch (e: Exception) {
                                executionStatus = ExecutionStatus.FAILED
                                failedCount++
                                executionSummary.append(
                                    "Cause: " + e.message + (e.cause?.let { " # " + it.toString() + (it.cause ?: "") }
                                        ?: "")
                                )
                                logger.info("Record failed: Cause: " + e.formatMessage())
                            }
                            csvPrinter.printRecord(
                                *csvRecord.map { CsvUtils.escapeAndSanitizeCsvField(it) }.toList().toTypedArray(),
                                CsvUtils.escapeAndSanitizeCsvField(executionStatus.value),
                                CsvUtils.escapeAndSanitizeCsvField(executionSummary.toString())
                            )
                        }
                    }
                }
            }
        }

        //To Process Last remaining Contract from the imported file
        persistContractAndCleanupContractSpace(
            contractAssets, contractEntitlements, contract!!, assetEntitlementsMap, assetItemInstances, isIncrementalLoad
        )
        assetsProcessed.clear()

        return ImportExecutionResponse(
            FileUploadStatus.Completed,
            successCount,
            failedCount,
            startTimeStamp,
            Duration.between(startTimeStamp, LocalDateTime.now()).toMillis(),
            FileUploadStatus.Completed.name
        )
    }

    private fun saveRawData(
        contractRecord: ContractRecord,
        contractStatus: ContractStatus,
        entitlementStatus: com.r3.ncr.api.model.enum.ServiceStatus
    ){
        val assetClassServiceMap = contractRecord.customerNbr?.let { cachingService.getCustomerAssetClassServiceCache(it) }
        val assetClassServiceData = assetClassServiceMap?.get("${contractRecord.subLineProductId?.substring(0, 4)}_${contractRecord.serviceNbr}")

        val quoteNbr = if (contractRecord.subLineServiceOrderId == "10001-1") {
            assetClassServiceData?.quoteNbr
        } else {
            contractRecord.subLineServiceOrderId
        }

        val assetServicesData = assetServicesRawRepository.findByContractNbrAndContractModifierAndSublineNbr(
            contractRecord.contractNbr!!,
            contractRecord.contractModifier!!,
            contractRecord.subLineNbr!!
        )

        val assetServicesRawData = if (assetServicesData != null) {
            contractRecord.toAssetServicesRawModel(assetServicesData.id!!, assetServicesData.createdAt, quoteNbr, serviceStatus = entitlementStatus,
                isProcessed = true, annualRate = contractRecord.annualRate, contractStatus = contractStatus, sublineStatus = entitlementStatus)
        } else {
            contractRecord.toAssetServicesRawModel(id = UUID.randomUUID().toString(), quoteNbr = quoteNbr, serviceStatus = entitlementStatus,
                isProcessed = true, annualRate = contractRecord.annualRate, contractStatus = contractStatus, sublineStatus = entitlementStatus)
        }
        assetServicesRawRepository.save(assetServicesRawData)
    }

    private fun getContract(contractRecord: ContractRecord, fileId: String, modifiedBy: String) : Contract{
        val customer = customerRepository.findByCustomerNbr(contractRecord.customerNbr!!)
            ?: throw DataIntegrityViolationException("Customer ${contractRecord.customerNbr} either deleted or doesn't exists")

        if(customer.customerNbr != contractRecord.customerNbr){
            throw DataIntegrityViolationException("Customer mismatch: Existing - New[${customer.customerNbr} - ${contractRecord.customerNbr}] ")
        }

        val uploadedContractStatus = determineContractStatus(contractRecord.contractStatus!!)
        return contractRepository.findByContractNbrAndContractModifier(
            contractRecord.contractNbr!!, contractRecord.contractModifier!!
        )?.copy(
            status = uploadedContractStatus,
            fileId = fileId,
            recent = true,
            updatedBy = modifiedBy,
            updatedAt = LocalDateTime.now()
        ) ?: contractRecord.toModel(
            id = UUID.randomUUID().toString(),
            status = uploadedContractStatus,
            createdBy = modifiedBy,
            customer = customer,
            fileId = fileId
        )
    }

    private fun createContractRecord(csvRecord: CSVRecord): ContractRecord{
        val headerAgreementId = csvRecord.get(HeaderAgreementID)
        val country = csvRecord.get(HeaderCountryCode)
        val contractNbr = csvRecord.get(HeaderContractNumber)
        val contractModifier = csvRecord.get(HeaderContractModifier)
        val contractCategory = csvRecord.get(HeaderContractCategory)
        val contractStartDate = csvRecord.get(HeaderStartDate)
        val contractEndDate = csvRecord.get(HeaderEndDate)
        val contractStatus = csvRecord.get(HeaderStatus).uppercase()
        val customerNbr = csvRecord.get(HeaderCustomerNumber)
        val serviceNbr = csvRecord.get(ServiceNameNbr)
        val serviceLineNbr = csvRecord.get(ServiceLineNumber)
        val serviceStatus = csvRecord.get(ServiceStatus).uppercase()

        val subLineProductId = csvRecord.get(SubLineNameProductId)
        val subLineNbr = csvRecord.get(SubLineNumber)
        val subLineDescription = csvRecord.get(SubLineDescription)
        val subLineStatus = csvRecord.get(SubLineStatus).uppercase()
        val subLineSerialNbr = csvRecord.get(SubLineSerialNumber)
        val subLineItemInstanceNbr = csvRecord.get(SubLineItemInstanceNumber)
        val subLineExternalRefNbr = csvRecord.get(SubLineExternalReferenceNumber)
        val subLineInstalledSiteNbr = csvRecord.get(SubLineInstalledAtInIB)
        val subLineStartDate = csvRecord.get(SubLineStartDate)
        val subLineEndDate = csvRecord.get(SubLineEndDate)
        val subLineTerminationDate = csvRecord.get(SubLineTerminationDate)
        val subLinePreviousCustomerNbr = csvRecord.get(SubLinePreviousCustomerNumber)
        val subLinePreviousSiteNbr = csvRecord.get(SubLinePreviousSiteNumber)
        val softwareKeyId = csvRecord.get(SoftwareKey)
        val coverageCode = csvRecord.get(CoverageCode)
        val serviceTerminationDate = csvRecord.get(ServiceTerminationDate)
        val subLineServiceOrderID = csvRecord.get(SubLineServiceOrderID)
        val annualRate = csvRecord.get(SubLineUnitPrice)

        val contractRecord = ContractRecord(
            contractNbr = contractNbr,
            contractModifier = contractModifier,
            category = resolveContractCategory(contractCategory),
            customerNbr = customerNbr,
            ncrId = headerAgreementId,
            contractStatus = contractStatus,
            contractStartDate = contractStartDate,
            contractEndDate = contractEndDate,
            country = country,

            serviceNbr = serviceNbr,
            serviceLineNbr = serviceLineNbr,
            serviceStatus = serviceStatus,
            serviceTerminationDate = serviceTerminationDate,

            subLineProductId = subLineProductId,
            subLineNbr = subLineNbr,
            subLineDescription = subLineDescription,
            subLineStatus = subLineStatus,
            subLineServiceOrderId = subLineServiceOrderID ,
            subLineSerialNbr = subLineSerialNbr,
            subLineItemInstanceNbr = subLineItemInstanceNbr,
            subLineExternalRefNbr = subLineExternalRefNbr,
            subLineInstalledSiteNbr = subLineInstalledSiteNbr,
            subLineStartDate = subLineStartDate,
            subLineEndDate = subLineEndDate,
            subLineTerminationDate = subLineTerminationDate,
            subLinePreviousCustomerNbr = subLinePreviousCustomerNbr,
            subLinePreviousSiteNbr = subLinePreviousSiteNbr,
            annualRate = annualRate,
            softwareKeyId = softwareKeyId,
            coverageCode = coverageCode
        )
        return contractRecord
    }

    private fun isExistingCFSLine(contractRecord: ContractRecord): Boolean{
        return assetServicesRawRepository.findByContractNbrAndContractModifierAndSublineNbr(
            contractRecord.contractNbr!!, contractRecord.contractModifier!!, contractRecord.subLineNbr!!
        ) != null
    }

    private fun getChanges(contractRecord: ContractRecord): Pair<Boolean, String> {
        var isUpdate = false;
        val asr = assetServicesRawRepository.findByContractNbrAndContractModifierAndSublineNbr(
            contractRecord.contractNbr!!, contractRecord.contractModifier!!, contractRecord.subLineNbr!!
        )!!

        if(asr.agreementId != contractRecord.ncrId || asr.country != contractRecord.country ||
            asr.contractCategory != contractRecord.category || asr.headerStartDate != contractRecord.contractStartDate?.toDate() ||
            asr.headerEndDate != contractRecord.contractEndDate?.toDate() || asr.customerNbr != contractRecord.customerNbr ||
            asr.serviceLineNbr != contractRecord.serviceLineNbr || asr.sublineServiceOrderId != contractRecord.subLineServiceOrderId ||
            asr.serialNbr != contractRecord.subLineSerialNbr || asr.externalReferenceNumber != contractRecord.subLineExternalRefNbr ||
            asr.ncrSiteId != contractRecord.subLineInstalledSiteNbr || asr.prevCustomerNbr != contractRecord.subLinePreviousCustomerNbr ||
            asr.prevSiteNbr != contractRecord.subLinePreviousSiteNbr || asr.softwareKey != contractRecord.softwareKeyId){
            isUpdate = true
        }

        val changes = StringBuilder("Line has been updated. ")
        val contractStatus = determineContractStatus(contractRecord.contractStatus!!)
        if(asr.contractStatus != contractStatus){
            isUpdate = true
            changes.append("Header Status: ${asr.contractStatus} -> $contractStatus ")
        }
        if(asr.serviceTerminationDate != contractRecord.serviceTerminationDate?.toDate()){
            isUpdate = true
            changes.append("Service Termination Date: ${asr.serviceTerminationDate} -> ${contractRecord.serviceTerminationDate} ")
        }
        val incomingServiceStatus = determineServiceStatus(
            contractRecord.subLineStatus!!, contractRecord.subLineStartDate, contractRecord.subLineEndDate!!
        )
        if(asr.sublineStatus != incomingServiceStatus){
            isUpdate = true
            changes.append("SubLine Status: ${asr.sublineStatus} -> $incomingServiceStatus ")
        }
        if(asr.subLineStartDate != contractRecord.subLineStartDate?.toDate()){
            isUpdate = true
            changes.append("SubLine Start Date: ${asr.subLineStartDate} -> ${contractRecord.subLineStartDate} ")
        }
        if(asr.subLineEndDate != contractRecord.subLineEndDate?.toDate()){
            isUpdate = true
            changes.append("SubLine End Date: ${asr.subLineEndDate} -> ${contractRecord.subLineEndDate} ")
        }
        if(asr.subLineTerminationDate != contractRecord.subLineTerminationDate?.toDate()){
            isUpdate = true
            changes.append("SubLine Termination Date: ${asr.subLineTerminationDate} -> ${contractRecord.subLineTerminationDate} ")
        }

        if(asr.annualRate != contractRecord.annualRate){
            isUpdate = true
            changes.append("SubLine Unit Price: ${asr.annualRate} -> ${contractRecord.annualRate} ")
        }
        if(asr.coverageCode != contractRecord.coverageCode){
            isUpdate = true
            changes.append("Coverage Code: ${asr.coverageCode} -> ${contractRecord.coverageCode} ")
        }
        if(asr.serviceNbr != contractRecord.serviceNbr){
            isUpdate = true
            changes.append("Service Nbr: ${asr.serviceNbr} -> ${contractRecord.serviceNbr} ")
        }
        return Pair(isUpdate, changes.toString())
    }

    private fun resolveContractCategory(contractCategory: String): ContractCategory {
        return when {
            contractCategory.contains(
                ContractCategory.SERVICE.name, true
            ) -> ContractCategory.SERVICE

            contractCategory.contains(
                ContractCategory.WARRANTY.name, true
            ) -> ContractCategory.WARRANTY

            else -> ContractCategory.OTHER
        }
    }

    private fun findAsset(
        contractRecord: ContractRecord, isNewLine: Boolean, assetItemInstances: MutableSet<String>
    ): Asset {
        val asset = assetRepository.findByItemInstance(contractRecord.subLineItemInstanceNbr!!)
        if(asset == null || (asset.ibStatus == IBStatus.D && isNewLine)){
            assetItemInstances.remove(contractRecord.subLineItemInstanceNbr)
            throw DataIntegrityViolationException("Could not find Asset: Instance Nbr[${contractRecord.subLineItemInstanceNbr}].")
        }
        return asset
    }

    private fun persistContractAndCleanupContractSpace(
        contractAssets: MutableSet<ContractAssets>,
        contractEntitlements: MutableSet<Entitlement>,
        contract: Contract?,
        assetEntitlementsMap: MutableMap<String, MutableSet<Entitlement>>,
        assetItemInstances: MutableSet<String>,
        isIncrementalLoad : Boolean
    ) {
        if(contract == null) return
        logger.debug("Start Persisting Contract")
        val updatedContractAssets = mutableSetOf<ContractAssets>()
        val existingContractAssets = contractAssetsRepository.findContractAssetsByContractId(contract.id!!).toMutableSet()
        val assetIdItemInstanceMap = contractAssets.associateBy({it.assetId}, {it.itemInstanceNbr})
        logger.debug("Populate Contract Assets")
        // Add existing contract assets and any new contract assets fetched from input csv
        if(existingContractAssets.isNotEmpty()){
            existingContractAssets.forEach {
                if(assetIdItemInstanceMap.containsKey(it.assetId)){
                    updatedContractAssets.add(it.copy(itemInstanceNbr = assetIdItemInstanceMap[it.assetId]))
                }else{
                    val a = assetRepository.getReferenceById(it.assetId!!)
                    updatedContractAssets.add(it.copy(itemInstanceNbr = a.itemInstance))
                }
            }

            contractAssets.forEach { ca->
                var found = false;
                existingContractAssets.forEach { eca ->
                    if(eca.assetId == ca.assetId){
                        found = true;
                    }
                }
                if(!found){
                    updatedContractAssets.add(ca)
                }
            }
        }else{
            updatedContractAssets.addAll(contractAssets)
        }


//        logger.debug("Populate Contract Entitlements")
//        contract.entitlements.forEach{ ce ->
//            if(!contractEntitlements.contains(ce)){
//                contractEntitlements.add(ce)
//            }
//        }

        logger.debug("Populate Asset Entitlements")
        val skippedItemInstances = assetEntitlementsMap.keys - assetItemInstances
        skippedItemInstances.forEach { assetEntitlementsMap.remove(it) }
        assetEntitlementsMap.keys.forEach{ itemInstance ->
            val asset = assetRepository.findByItemInstance(itemInstance)!!
            val updated = assetEntitlementsMap[itemInstance]?: mutableSetOf()
//            asset.entitlements.forEach{ entitlement ->
//                if(!updated.contains(entitlement)){
//                    updated.add(entitlement)
//                }
//            }
        }

//        contractService.onLedgerContractCreateUpdate(
//            listOf(contract.copy(
//                entitlements = contractEntitlements, assets = updatedContractAssets
//            )), assetEntitlementsMap
//        )

        val activeItemInstances = assetEntitlementsMap.filter {
            val activeServices =
                it.value.count { service -> service.serviceStatus == com.r3.ncr.api.model.enum.ServiceStatus.ACTIVE }
            activeServices > 0
        }.keys

        val itemInstanceToProcess = assetItemInstances.intersect(activeItemInstances)

        if(assetItemInstances.isNotEmpty()) {
            if(isIncrementalLoad){
                val serviceNumbers = contractEntitlements.mapNotNull { it.serviceNbr }.toSet()
                val assetIds = suggestedEntitlementRepository.findAssetWithAddSuggestion(serviceNumbers).mapNotNull { it.assetId }
                assetRepository.findIdAndItemInstanceByIds(assetIds).forEach { entry ->
                    assetRepository.markScanProcessRequire(entry[0] as String, entry[1] as String)
                }
            }
            assetRepository.findAssetsByItemInstances(itemInstanceToProcess.toList()).forEach { asset ->
                assetRepository.markScanProcessRequireByItemInstance(asset.id!!, asset.itemInstance!!)
            }
        }

        //clean-up all the In-memory Details related to previous Contract
        contractAssets.clear()
        assetEntitlementsMap.clear()
        contractEntitlements.clear()
        assetItemInstances.clear()
    }

    private fun validateRecord(contractRecord: ContractRecord): Boolean {
        val errorMessage = StringBuilder()
        try {
            errorMessage.append(listOf(
                contractRecord.contractNbr.validate(
                    fieldName = "Contract Nbr",
                    mandatory = true,
                    maxLen = ContractNbrValidation.maxLength,
                    minLen = ContractNbrValidation.minLength,
                    rules = listOf(ValidationRule.Digit)
                ), contractRecord.contractModifier.validate(
                    fieldName = "Contract Modifier",
                    mandatory = true,
                    maxLen = 5,
                    minLen = 3,
                    rules = listOf(ValidationRule.AlphaNum)
                ), contractRecord.customerNbr.validate(
                    fieldName = "Customer Nbr",
                    mandatory = true,
                    maxLen = CustomerNbrValidation.maxLength,
                    minLen = CustomerNbrValidation.minLength,
                    rules = CustomerNbrValidation.rules
                ), contractRecord.subLineInstalledSiteNbr.validate(
                    fieldName = "Sub-line Installed at in IB",
                    mandatory = true,
                    maxLen = SiteNbrValidation.maxLength,
                    minLen = SiteNbrValidation.minLength
                ), contractRecord.contractStatus.validate(
                    fieldName = "Header Status", mandatory = true, maxLen = 15
                ), contractRecord.serviceNbr.validate(
                    fieldName = "Service Name",
                    mandatory = true,
                    maxLen = ServiceNbrValidation.maxLength,
                    minLen = ServiceNbrValidation.minLength
                ), contractRecord.subLineItemInstanceNbr.validate(
                    fieldName = "SubLine ItemInstance Nbr",
                    mandatory = true,
                    maxLen = ItemInstanceNbrValidation.maxLength,
                    minLen = ItemInstanceNbrValidation.minLength
                ), contractRecord.subLineStatus.validate(
                    fieldName = "SubLine Status", mandatory = true, maxLen = 15
                ), contractRecord.contractStartDate.validate(
                    fieldName = "Header Start Date", rules = listOf(
                        ValidationRule.Date
                    )
                ), contractRecord.contractEndDate.validate(
                    fieldName = "Header End Date", rules = listOf(
                        ValidationRule.Date
                    )
                ), contractRecord.subLineStartDate.validate(
                    fieldName = "SubLine StartDate", rules = listOf(ValidationRule.Date)
                ), contractRecord.subLineEndDate.validate(
                    fieldName = "SubLine EndDate", mandatory = true, rules = listOf(ValidationRule.Date)
                )
            ).filter { it.message.isNotEmpty() }.joinToString { it.message })

            if (cachingService.getCustomerCache(contractRecord.customerNbr!!) == null) {
                errorMessage.append(" # CustomerNbr doesn't exist. Try creating Customer first.")
            }

            if (contractRecord.customerNbr.isNotBlank() && !isExpiredOrTerminated(contractRecord.subLineStatus!!)){
                val dbSite = cachingService.getCustomerSiteCache(contractRecord.customerNbr)
                    ?.find { it.siteNbr == contractRecord.subLineInstalledSiteNbr }
                if(dbSite == null){
                    errorMessage.append(" # SubLine Installed SiteNbr (${contractRecord.subLineInstalledSiteNbr}) doesn't exist. Try creating Site first.")
                }else if(dbSite.siteStatusCode == AccountSiteStatus.I && !isExistingCFSLine(contractRecord)){
                    errorMessage.append(" # SubLine Installed SiteNbr (${contractRecord.subLineInstalledSiteNbr}) is Inactive.")
                }
            }
        } catch (e: Exception) {
            throw RecordValidationFailedException(" # Record validation failed. " + errorMessage + e.formatMessage())
        }

        if (errorMessage.isNotBlank()) {
            throw RecordValidationFailedException(errorMessage.toString())
        }
        return true
    }

    private fun isExpiredOrTerminated(sublineStatus: String): Boolean =
        (sublineStatus == com.r3.ncr.api.model.enum.ServiceStatus.TERMINATED.name
                || sublineStatus == com.r3.ncr.api.model.enum.ServiceStatus.EXPIRED.name)

    private fun determineServiceStatus(
        serviceStatusString: String,
        startDate: String?,
        endDate: String
    ): com.r3.ncr.api.model.enum.ServiceStatus {
        val statusFromString = enumStatusValueOfOrNull(serviceStatusString, com.r3.ncr.api.model.enum.ServiceStatus.OTHER)
        val status = when (statusFromString) {
            com.r3.ncr.api.model.enum.ServiceStatus.ACTIVE -> com.r3.ncr.api.model.enum.ServiceStatus.ACTIVE
            com.r3.ncr.api.model.enum.ServiceStatus.HOLD -> com.r3.ncr.api.model.enum.ServiceStatus.ACTIVE
            com.r3.ncr.api.model.enum.ServiceStatus.ENTERED -> com.r3.ncr.api.model.enum.ServiceStatus.ACTIVE
            else -> statusFromString
        }
        val startDateValid = if (startDate.isNullOrEmpty()) true else startDate.toLocalDateTime().toLocalDate()
            .isBeforeOrEqual(LocalDate.now())
        val endDateValid = endDate.toLocalDateTime().toLocalDate().isAfterOrEqual(LocalDate.now())
        return if (status != com.r3.ncr.api.model.enum.ServiceStatus.ACTIVE) {
            status!!
        } else if (!startDateValid) {
            com.r3.ncr.api.model.enum.ServiceStatus.OTHER
        } else if (!endDateValid) {
            com.r3.ncr.api.model.enum.ServiceStatus.EXPIRED
        } else {
            status
        }
    }

    private fun determineContractStatus(
        contractStatusString: String
    ): ContractStatus {
        val status = when (enumStatusValueOfOrNull(contractStatusString, ContractStatus.OTHER)) {
            ContractStatus.ACTIVE -> ContractStatus.ACTIVE
            ContractStatus.HOLD -> ContractStatus.ACTIVE
            ContractStatus.QA_HOLD -> ContractStatus.ACTIVE
            else -> enumValueOfOrNull(contractStatusString, ContractStatus.OTHER)
        }
        return status!!
    }
}