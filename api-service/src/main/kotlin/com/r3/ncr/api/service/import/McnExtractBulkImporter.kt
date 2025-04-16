package com.r3.ncr.api.service.import

import com.r3.ncr.api.client.dto.AssetDataWrapper
import com.r3.ncr.api.dto.ImportExecutionResponse
import com.r3.ncr.api.enums.FileUploadStatus
import com.r3.ncr.api.exception.RecordValidationFailedException
import com.r3.ncr.api.extensions.*
import com.r3.ncr.api.model.*
import com.r3.ncr.api.repository.*
import com.r3.ncr.api.service.AssetService
import com.r3.ncr.api.service.ContractService
import com.r3.ncr.api.service.import.ImportFieldValidation.*
import com.r3.ncr.api.service.import.McnExtractBulkImporter.MCNHeaders.*
import com.r3.ncr.api.service.import.data.ContractRecord
import com.r3.ncr.api.service.import.data.toAssetModel
import com.r3.ncr.api.service.import.data.toAssetServicesRawModel
import com.r3.ncr.api.service.import.data.toModel
import com.r3.ncr.api.service.support.CachingService
import com.r3.ncr.cordapp.states.ServiceCategory
import com.r3.ncr.cordapp.states.asset.AssetServiceStatus
import com.r3.ncr.cordapp.states.contract.ContractStatus
import com.r3.ncr.cordapp.states.contract.ContractCategory
import org.apache.commons.csv.CSVFormat
import org.apache.commons.csv.CSVParser
import org.apache.commons.csv.CSVPrinter
import org.slf4j.Logger
import org.slf4j.LoggerFactory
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
    private val siteRepository: SiteRepository,
    private val contractAssetsRepository: ContractAssetsRepository,
    private val assetService: AssetService,
    private val assetRepository: AssetRepository,
    private val assetServicesRawRepository: AssetServicesRawRepository,
    private val cachingService: CachingService
) : BaseBulkImporter() {
    private val logger: Logger = LoggerFactory.getLogger(this::class.java)

    private enum class MCNHeaders {
        SelectionCheck, HeaderFlexField1, HeaderFlexField2, HeaderAgreementStartDate, HeaderAgreementEndDate, HeaderHoldReason, HeaderContractSubType, HeaderAgreementID, HeaderNewForNewDuration, HeaderGSACODE, HeaderFinalPriceModifier, HeaderMigrationContractNumber, HeaderTerminationReasonApproval, HeaderOfferPortfolio, InvoiceZeroAmounts, HeaderSuspendCredits, HeaderCountryCode, HeaderContractCategory, HeaderContractNumber, HeaderContractModifier, HeaderStartDate, HeaderEndDate, HeaderExtendedAmount, HeaderCurrency, HeaderStatus, HeaderShortDescription, HeaderCustomerNumber, HeaderCustomerName, HeaderContactRole, HeaderContactName, HeaderBillTo, HeaderPriceList, HeaderPaymentTerms, HeaderInvoicingRule, HeaderBillingPeriod, HeaderBillingStreamDuration, HeaderBillingStreamPeriod, HeaderOffset, HeaderTransactionType, HeaderARInterfaced, HeaderHoldBilling, HeaderPONumber, HeaderConversionRateType, IsHeaderTaxExempt, HeaderRenewalProcess, HeaderRenewalPricingMethod, HeaderRenewalRenewUpTo, HeaderRenewalMarkUp, HeaderTerminationDate, HeaderDateRenewed, HeaderContractGroup, HeaderDescription, HeaderComments, ServiceTerminationDate, ServicePackageId, ServiceSubPackageId, ServiceLevelFlexField6, ServiceLevelFlexField7, ServiceLevelFlexField8, ServiceLevelFlexField9, ServiceLevelFlexField10, ServiceLevelFlexField11, ServiceLevelFlexField12, ServiceLevelFlexField14, ServiceLevelFlexField15, ServiceTerminationReasonApproval, ServiceLineNumber, ServiceType, IsServiceExempt, ServiceNameNbr, ServiceLineRefPO, ServiceBillTo, ServiceShipTo, ServiceShipToName, ServiceShipToAddress, ServiceCity, Routing, ReverseLogistics, SourcingLocation, ServiceState, ServiceZip, ServiceStoreNumber, ServiceCustomerContactRole, ServiceCustomerContactName, ServiceInvoiceText, ServiceStatus, ServiceStartDate, ServiceEndDate, ServiceRenewalType, ServiceRevenueDistribution1, ServicePercent1, ServiceRevenueDistribution2, ServicePercent2, MDMProductIdentifier, MDMProductDescription, MDMSolutionIdentifier, MDMSolutionDescription, SubLineDescriptiveFlexField1, SubLineDescriptiveFlexField2, SubLineDescriptiveFlexField3, SubLineDescriptiveFlexField4, SubLineWarrantyExpirationReasonCode, SubLineDescriptiveFlexField6, SubLineDescriptiveFlexField7, SubLineDescriptiveFlexField8, SubLineDescriptiveFlexField9, ServicedQuantity, SubLineDescriptiveFlexField11, SubLineDescriptiveFlexField12, SubLineTerminationReasonApproval, SubLineServiceOrderID, SubLineServicesOMOrderLine, SubLineNumber, SubLineCoveredLevel, SubLinePreviousProductID, SubLineNameProductId, SubLineStatus, SubLinePreviousSerialNumber, SubLineSerialNumber, SubLineDescription, SubLineItemInstanceNumber, SubLineIBProductStatus, SubLineExternalReferenceNumber, SubLineInstalledAtInIB, SubLineWOTQuoteNumber, SubLineSalesOrderNumber, SubLineSPOTIDFromIB, SubLineSecurityRiskFromIB, SubLineServiceTagFromIB, SubLinePONumber, SubLineStartDate, SubLineEndDate, SubLineTerminationDate, SubLineRenewalType, SubLineInvoiceText, SubLineMoveToSite, SubLineMoveToCustomer, SubLineMoveToDate, SubLinePreviousCustomerNumber, SubLinePreviousSiteNumber, SubLineUnitPrice, SubLineSubtotal, ServiceTaxStatus, ServiceTaxCode, SubLineInvoicingRule, SubLineAccountingRule, SubLineBillFrom1, SubLineBillTo1, SubLineInterfaceDate1, SubLineAmount1, SubLineBillFrom2, SubLineBillTo2, SubLineInterfaceDate2, SubLineAmount2, SubLineBillFrom3, SubLineBillTo3, SubLineInterfaceDate3, SubLineAmount3, SubLineBillFrom4, SubLineBillTo4, SubLineInterfaceDate4, SubLineAmount4, SubLineBillFrom5, SubLineBillTo5, SubLineInterfaceDate5, SubLineAmount5, SubLineBillFrom6, SubLineBillTo6, SubLineInterfaceDate6, SubLineAmount6, SubLineBillFrom7, SubLineBillTo7, SubLineInterfaceDate7, SubLineAmount7, SubLineBillFrom8, SubLineBillTo8, SubLineInterfaceDate8, SubLineAmount8, SubLineBillFrom9, SubLineBillTo9, SubLineInterfaceDate9, SubLineAmount9, SubLineBillFrom10, SubLineBillTo10, SubLineInterfaceDate10, SubLineAmount10, SubLineBillFrom11, SubLineBillTo11, SubLineInterfaceDate11, SubLineAmount11, SubLineBillFrom12, SubLineBillTo12, SubLineInterfaceDate12, SubLineAmount12, SoftwareKey, SoftwareKeyEffectiveDate, SoftwareKeyExpirationDate, EntitlementExpirationDate, RQSID, ESDLFlag, MediaType, LicenseModel, LicenseStartDate, LicenseEndDate, CITVendor, MDMProductIdentifier1, MDMProductDescriptionX, MDMSolutionIdentifierX, MDMSolutionDescriptionX, CRBReferenceNumber, CLEID, IBPackageID, IBSubpackageID, PriceChangeReasonCode, PriceChangeDateQLID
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
        lateinit var customer: Customer
        var contract: Contract? = null
        val assetEntitlementsMap: MutableMap<String, MutableSet<Entitlement>> = HashMap()
        val assetsProcessed: MutableSet<String> = mutableSetOf()
        assetServicesRawRepository.updateProcessedStatus(false)
        importFile.bufferedReader().use { inBufferedReader ->
            summaryFile.bufferedWriter().use { outBufferedWriter ->
                prepareSummaryHeader(inBufferedReader, outBufferedWriter, 1) //To Skip Source Headers & write

                CSVParser(
                    inBufferedReader, CSVFormat.Builder.create().setHeader(MCNHeaders::class.java).build()
                ).use { csvParser ->
                    CSVPrinter(outBufferedWriter, CSVFormat.Builder.create().build()).use { csvPrinter ->

                        for (csvRecord in csvParser) {
                            if(isResetRequested) return null

                            var executionStatus = false
                            val executionSummary = StringBuilder()
                            try {
                                val headerAgreementId = csvRecord.get(HeaderAgreementID)
                                val country = csvRecord.get(HeaderCountryCode)
                                val contractNbr = csvRecord.get(HeaderContractNumber)
                                val contractModifier = csvRecord.get(HeaderContractModifier)
                                val contractCategory = csvRecord.get(HeaderContractCategory)
                                val contractStartDate = csvRecord.get(HeaderStartDate)
                                val contractEndDate = csvRecord.get(HeaderEndDate)
                                val contractStatus = csvRecord.get(HeaderStatus).uppercase()
                                val customerNbr = csvRecord.get(HeaderCustomerNumber)
                                val serviceTerminationDate = csvRecord.get(ServiceTerminationDate)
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
                                val subLineServiceOrderID = csvRecord.get(SubLineServiceOrderID)
                                val subLineNameProductId = csvRecord.get(SubLineNameProductId)
                                val serviceNameNbr = csvRecord.get(ServiceNameNbr)
                                val annualRate = csvRecord.get(SubLineUnitPrice)

                                val contractRecord = ContractRecord(
                                    contractNbr = contractNbr,
                                    contractModifier = contractModifier,
                                    category = resolveContractCategory(contractCategory),
                                    ncrId = headerAgreementId,
                                    customerNbr = customerNbr,
                                    contractStatus = contractStatus,
                                    contractStartDate = contractStartDate,
                                    contractEndDate = contractEndDate,
                                    serviceNbr = serviceNbr,
                                    serviceLineNbr = serviceLineNbr,
                                    serviceStatus = serviceStatus,
                                    subLineProductId = subLineProductId,
                                    subLineNbr = subLineNbr,
                                    subLineDescription = subLineDescription,
                                    subLineStatus = subLineStatus,
                                    subLineSerialNbr = subLineSerialNbr,
                                    subLineItemInstanceNbr = subLineItemInstanceNbr,
                                    subLineExternalRefNbr = subLineExternalRefNbr,
                                    subLineInstalledSiteNbr = subLineInstalledSiteNbr,
                                    subLineStartDate = subLineStartDate,
                                    subLineEndDate = subLineEndDate,
                                    subLineTerminationDate = subLineTerminationDate,
                                    subLinePreviousCustomerNbr = subLinePreviousCustomerNbr,
                                    subLinePreviousSiteNbr = subLinePreviousSiteNbr,
                                    softwareKeyId = softwareKeyId,
                                    country = country
                                )

                                currentContractIdentifier = "$contractNbr-$contractModifier"
                                if (validateRecord(contractRecord)) {
                                    if (previousContractIdentifier == null || previousContractIdentifier != currentContractIdentifier) {
                                        if (previousContractIdentifier != null) {
                                            persistContractAndCleanupContractSpace(
                                                contractAssets, contractEntitlements, contract!!, assetEntitlementsMap
                                            )
                                        }
                                        previousContractIdentifier = currentContractIdentifier

                                        // Initialize Customer & Contract for New Contract Processing
                                        customer = customerRepository.findByCustomerNbr(contractRecord.customerNbr!!)
                                            ?: throw DataIntegrityViolationException("Customer ${contractRecord.customerNbr} either deleted or doesn't exists")

                                        val uploadedContractStatus = determineContractStatus(contractRecord.contractStatus!!)

                                        contract = contractRepository.findByContractNbrAndContractModifier(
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

                                        if (contract!!.customer!!.customerNbr != contractRecord.customerNbr) {
                                            throw DataIntegrityViolationException("Customer mismatch: Existing - New[${contract!!.customer!!.customerNbr} - ${contractRecord.customerNbr}] ")
                                        }
                                    }

                                    //Individual Record Processing Starts Here
                                    val asset = findOrCreateAsset(contractRecord, customer, modifiedBy, fileId).copy(autoUpdated = false)
                                    assetRepository.resetAutoUpdated(asset.id!!)
                                    asset.site?.let { assetSite ->
                                        if (assetSite.ncrSiteId != subLineInstalledSiteNbr) {
                                            logger.debug("Asset [InstanceNbr- ${contractRecord.subLineItemInstanceNbr}] current Location/Site(${assetSite.ncrSiteId}) different than Site[$subLineInstalledSiteNbr] in MCN extract")
                                            executionSummary.append(" Info: Asset[${contractRecord.subLineItemInstanceNbr}]] existing InstalledSite(${assetSite.ncrSiteId}) differs $subLineInstalledSiteNbr")
                                        }
                                    }

                                    val assetClassServiceMap = customerNbr?.let { cachingService.getCustomerAssetClassServiceCache(it) }
                                    val assetClassServiceData = assetClassServiceMap?.get("${subLineNameProductId.substring(0, 4)}_$serviceNameNbr")
                                    val quoteNbr = if (subLineServiceOrderID == "10001-1") {
                                        assetClassServiceData?.quoteNbr
                                    } else {
                                        subLineServiceOrderID
                                    }

                                    // Store the contract and sub-line details required for the Mac Terminate Report
                                    val assetServicesData = assetServicesRawRepository.findByItemInstanceAndServiceNbr(
                                        contractRecord.subLineItemInstanceNbr!!,
                                        contractRecord.serviceNbr!!
                                    )

                                    val entitlementStatus = determineServiceStatus(contractRecord.subLineStatus!!, contractRecord.subLineStartDate, contractRecord.subLineEndDate!!)
                                    logger.debug("subLineStatus: ${contractRecord.subLineStatus} subLineStartDate: ${contractRecord.subLineStartDate} subLineEndDate: ${contractRecord.subLineEndDate}")
                                    logger.debug("determined entitlementStatus is: {}", entitlementStatus)

                                    var assetServicesRawData = if (assetServicesData != null) {
                                        contractRecord.toAssetServicesRawModel(assetServicesData.id!!, assetServicesData.createdAt, quoteNbr, serviceStatus =entitlementStatus,
                                            isProcessed = true, annualRate = annualRate)
                                    } else {
                                        contractRecord.toAssetServicesRawModel(id = UUID.randomUUID().toString(), quoteNbr = quoteNbr, serviceStatus = entitlementStatus,
                                            isProcessed = true, annualRate = annualRate)
                                    }
                                    assetServicesRawRepository.save(assetServicesRawData)

                                    val entitlement = Entitlement(
                                        serviceNbr = contractRecord.serviceNbr,
                                        serviceCategory = if (contractRecord.category == ContractCategory.WARRANTY) ServiceCategory.WARRANTY else ServiceCategory.SERVICE,
                                        serviceStatus = entitlementStatus,
                                        isactive = entitlementStatus == com.r3.ncr.api.model.enum.ServiceStatus.ACTIVE,
                                        createdBy = modifiedBy,
                                        updatedBy = modifiedBy,
                                        terminationDate = if (!serviceTerminationDate.isNullOrBlank()) serviceTerminationDate.toLocalDateTime()
                                            .toLocalDate() else null,
                                        recent = true
                                    )

                                    //Allow update to entitlements for an Asset of Active Contract provided asset is not marked as frozen OR Asset moved to any new Active Contract
                                    if (contract!!.status == ContractStatus.ACTIVE && !asset.updateFrozen) {
                                        val entitlements = if (assetsProcessed.contains(asset.id)) {
                                            assetEntitlementsMap[contractRecord.subLineItemInstanceNbr]
                                                ?: asset.entitlements
                                        } else {
                                            assetsProcessed.add(asset.id)
                                            mutableSetOf()
                                        }

                                        if (entitlementStatus ==  com.r3.ncr.api.model.enum.ServiceStatus.ACTIVE) {
                                            val existing = entitlements.filter {
                                                it.serviceNbr == entitlement.serviceNbr
                                            }
                                            if (existing.isNotEmpty()) {
                                                entitlements.remove(existing.first())
                                            }
                                            entitlements.add(entitlement)
                                        }
                                        assetEntitlementsMap[asset.itemInstance!!] = entitlements
                                    } else {
                                        executionSummary.append(" Info: No update to Asset services for Contract in Non-Active[Hold/Expired/Terminate...] Status")
                                    }

                                    if (entitlementStatus ==  com.r3.ncr.api.model.enum.ServiceStatus.ACTIVE) {
                                        contractEntitlements.add(entitlement)

                                        contractAssets.add(
                                            ContractAssets(
                                                assetId = asset.id,
                                                itemInstanceNbr = asset.itemInstance,
                                                status = enumValueOfOrNull(
                                                    entitlementStatus.name,
                                                    AssetServiceStatus.OTHER
                                                ),
                                                endDate = subLineEndDate?.toLocalDateTime()?.toLocalDate(),
                                                fileId = fileId,
                                                recent = true,
                                                isactive = (entitlementStatus == com.r3.ncr.api.model.enum.ServiceStatus.ACTIVE)
                                            )
                                        )
                                    }

                                    executionStatus = true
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
                                    logger.info("$totalCount Record processed successCount: $successCount failedCount: $failedCount")
                                }
                            } catch (e: Exception) {
                                failedCount++
                                executionSummary.append(
                                    "Cause: " + e.message + " # " + (e.cause?.let { it.toString() + (it.cause ?: "") }
                                        ?: "")
                                )
                                logger.info("Record failed: Cause: " + e.formatMessage())
                            }
                            csvPrinter.printRecord(
                                *csvRecord.toList().toTypedArray(),
                                (if (executionStatus) "Record Accepted" else "Fail"),
                                executionSummary
                            )
                        }
                    }
                }
            }
        }

        //To Process Last remaining Contract from the imported file
        if(contract!=null) {
            persistContractAndCleanupContractSpace(
                contractAssets, contractEntitlements, contract!!, assetEntitlementsMap
            )
        }

        //hard delete delta records after latest CFS file upload
        val assetServicesRawToDelete = assetServicesRawRepository.findByIsProcessed(false)
        if(assetServicesRawToDelete.isNotEmpty()){
            assetServicesRawRepository.deleteUnprocessed()
        }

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

    private fun findOrCreateAsset(
        contractRecord: ContractRecord, customer: Customer, modifiedBy: String, fileId: String
    ): Asset {
        return assetRepository.findByItemInstance(contractRecord.subLineItemInstanceNbr!!) ?: run {
            val site = siteRepository.findByNcrSiteId(contractRecord.subLineInstalledSiteNbr!!)
            val tAsset = contractRecord.toAssetModel(
                createdBy = modifiedBy, customer = customer, site = site, fileId = fileId
            )

            assetService.onLedgerAssetCreateUpdate(
                mapOf(
                    Pair(
                        tAsset.itemInstance!!, AssetDataWrapper(
                            asset = tAsset,
                            isServiceUpdate = false,
                            isContractUpdate = false
                        )
                    )
                ), true
            )
            assetRepository.findByItemInstance(contractRecord.subLineItemInstanceNbr)
                ?: throw DataIntegrityViolationException("Couldn't finding Asset: Instance Nbr[${contractRecord.subLineItemInstanceNbr}]")
        }
    }

    private fun persistContractAndCleanupContractSpace(
        contractAssets: MutableSet<ContractAssets>,
        contractEntitlements: MutableSet<Entitlement>,
        contract: Contract,
        assetEntitlementsMap: MutableMap<String, MutableSet<Entitlement>>
    ) {
        logger.info("Start Persisting Contract")
        val ca = contractAssetsRepository.findContractAssetsByContractId(contract.id!!)
        logger.info("Fetched Contract Asset")
        if (ca.isNotEmpty()) {
            ca.forEach {
                val a = assetRepository.getReferenceById(it.assetId!!)
                contractAssets.add(
                    it.copy(itemInstanceNbr = a.itemInstance)
                )
            }
        }
        logger.info("Populate Contract Asset")
        val existingEntitlements = contract.entitlements
        if (existingEntitlements.isNotEmpty()) {
            contractEntitlements.forEach {
                val j = existingEntitlements.filter { ee ->
                    ee.serviceNbr == it.serviceNbr
                }
                if (j.isEmpty()) {
                    logger.debug("ADDING SERVICE : ${it.serviceNbr}")
                    existingEntitlements.add(it)
                } else {
                    logger.debug("SKIPPING SERVICE : ${it.serviceNbr}")
                }
            }
        }
        logger.info("Populate Entitlements")
        val updatedEntitlements = if (existingEntitlements.isNotEmpty()) {
            existingEntitlements
        } else contractEntitlements

        contractService.onLedgerContractCreateUpdate(
            listOf(contract.copy(
                entitlements = updatedEntitlements, assets = contractAssets
            )), assetEntitlementsMap
        )

        val assetItemInstances = assetEntitlementsMap.filter {
            val activeServices = it.value.filter { service -> service.serviceStatus == com.r3.ncr.api.model.enum.ServiceStatus.ACTIVE }.count()
            activeServices > 0
        }.keys

        if(assetItemInstances.isNotEmpty()) {
            assetRepository.markScanProcessRequireByItemInstance(assetItemInstances.toList())
        }

        //clean-up all the In-memory Details related to previous Contract
        contractAssets.clear()
        assetEntitlementsMap.clear()
        contractEntitlements.clear()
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

            if (contractRecord.customerNbr.isNotBlank() && cachingService.getCustomerSiteCache(contractRecord.customerNbr)
                    ?.find { it.siteNbr == contractRecord.subLineInstalledSiteNbr } == null
            ) {
                errorMessage.append(" # SubLine Installed SiteNbr (${contractRecord.subLineInstalledSiteNbr}) doesn't exist. Try creating Site first.")
            }
        } catch (e: Exception) {
            throw RecordValidationFailedException(" # Record validation failed. " + errorMessage + e.formatMessage())
        }

        if (errorMessage.isNotBlank()) {
            throw RecordValidationFailedException(errorMessage.toString())
        }
        return true
    }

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