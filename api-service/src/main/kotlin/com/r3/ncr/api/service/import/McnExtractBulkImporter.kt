package com.r3.ncr.api.service.import

import com.r3.ncr.api.dto.ImportExecutionResponse
import com.r3.ncr.api.enums.FileUploadStatus
import com.r3.ncr.api.exception.RecordValidationFailedException
import com.r3.ncr.api.extensions.formatMessage
import com.r3.ncr.api.extensions.toLocalDateTime
import com.r3.ncr.api.model.Entitlement
import com.r3.ncr.api.repository.AssetRepository
import com.r3.ncr.api.repository.ContractRepository
import com.r3.ncr.api.repository.CustomerRepository
import com.r3.ncr.api.service.ContractService
import com.r3.ncr.api.service.import.McnExtractBulkImporter.MCNHeaders.*
import com.r3.ncr.api.service.import.data.ContractRecord
import com.r3.ncr.api.service.import.data.toModel
import com.r3.ncr.api.service.support.CachingService
import com.r3.ncr.cordapp.states.contract.ContractStatus
import org.apache.commons.csv.CSVFormat
import org.apache.commons.csv.CSVParser
import org.apache.commons.csv.CSVPrinter
import org.slf4j.Logger
import org.slf4j.LoggerFactory
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.stereotype.Component
import java.io.File
import java.time.Duration
import java.time.LocalDateTime
import java.util.*

@Component
class McnExtractBulkImporter(
    private val contractService: ContractService,
    private val contractRepository: ContractRepository,
    private val customerRepository: CustomerRepository,
    private val assetRepository: AssetRepository,
    private val cachingService: CachingService
) : BaseBulkImporter() {
    private val logger: Logger = LoggerFactory.getLogger(this::class.java)

    private enum class MCNHeaders {
        SelectionCheck, HeaderFlexField1, HeaderFlexField2, HeaderAgreementStartDate, HeaderAgreementEndDate, HeaderHoldReason, HeaderContractSubType, HeaderAgreementID, HeaderNewForNewDuration,
        HeaderGSACODE, HeaderFinalPriceModifier, HeaderMigrationContractNumber, HeaderTerminationReasonApproval, HeaderOfferPortfolio, InvoiceZeroAmounts, HeaderSuspendCredits, HeaderCountryCode, HeaderContractCategory, HeaderContractNumber,
        HeaderContractModifier, HeaderStartDate, HeaderEndDate, HeaderExtendedAmount, HeaderCurrency, HeaderStatus, HeaderShortDescription,
        HeaderCustomerNumber, HeaderCustomerName, HeaderContactRole, HeaderContactName, HeaderBillTo, HeaderPriceList, HeaderPaymentTerms, HeaderInvoicingRule,
        HeaderBillingPeriod, HeaderBillingStreamDuration, HeaderBillingStreamPeriod, HeaderOffset, HeaderTransactionType, HeaderARInterfaced, HeaderHoldBilling, HeaderPONumber,
        HeaderConversionRateType, IsHeaderTaxExempt, HeaderRenewalProcess, HeaderRenewalPricingMethod, HeaderRenewalRenewUpTo, HeaderRenewalMarkUp, HeaderTerminationDate, HeaderDateRenewed, HeaderContractGroup, HeaderDescription, HeaderComments,
        ServiceTerminationDate, ServicePackageId, ServiceSubPackageId, ServiceLevelFlexField6, ServiceLevelFlexField7, ServiceLevelFlexField8, ServiceLevelFlexField9, ServiceLevelFlexField10, ServiceLevelFlexField11, ServiceLevelFlexField12, ServiceLevelFlexField14, ServiceLevelFlexField15, ServiceTerminationReasonApproval,
        ServiceLineNumber, ServiceType, IsServiceExempt, ServiceNameNbr, ServiceLineRefPO, ServiceBillTo, ServiceShipTo, ServiceShipToName, ServiceShipToAddress, ServiceCity, Routing,
        ReverseLogistics, SourcingLocation, ServiceState, ServiceZip, ServiceStoreNumber, ServiceCustomerContactRole, ServiceCustomerContactName, ServiceInvoiceText, ServiceStatus,
        ServiceStartDate, ServiceEndDate, ServiceRenewalType, ServiceRevenueDistribution1, ServicePercent1, ServiceRevenueDistribution2, ServicePercent2, MDMProductIdentifier, MDMProductDescription, MDMSolutionIdentifier, MDMSolutionDescription, SubLineDescriptiveFlexField1, SubLineDescriptiveFlexField2, SubLineDescriptiveFlexField3, SubLineDescriptiveFlexField4, SubLineWarrantyExpirationReasonCode, SubLineDescriptiveFlexField6, SubLineDescriptiveFlexField7, SubLineDescriptiveFlexField8, SubLineDescriptiveFlexField9, ServicedQuantity, SubLineDescriptiveFlexField11, SubLineDescriptiveFlexField12, SubLineTerminationReasonApproval,
        SubLineServiceOrderID, SubLineServicesOMOrderLine, SubLineNumber, SubLineCoveredLevel, SubLinePreviousProductID, SubLineNameProductId, SubLineStatus,
        SubLinePreviousSerialNumber, SubLineSerialNumber, SubLineDescription, SubLineItemInstanceNumber, SubLineIBProductStatus, SubLineExternalReferenceNumber, SubLineInstalledAtInIB,
        SubLineWOTQuoteNumber, SubLineSalesOrderNumber, SubLineSPOTIDFromIB, SubLineSecurityRiskFromIB, SubLineServiceTagFromIB, SubLinePONumber, SubLineStartDate,
        SubLineEndDate, SubLineTerminationDate, SubLineRenewalType, SubLineInvoiceText, SubLineMoveToSite, SubLineMoveToCustomer, SubLineMoveToDate, SubLinePreviousCustomerNumber,
        SubLinePreviousSiteNumber, SubLineUnitPrice, SubLineSubtotal, ServiceTaxStatus, ServiceTaxCode, SubLineInvoicingRule, SubLineAccountingRule, SubLineBillFrom1,
        SubLineBillTo1, SubLineInterfaceDate1, SubLineAmount1, SubLineBillFrom2, SubLineBillTo2, SubLineInterfaceDate2, SubLineAmount2, SubLineBillFrom3, SubLineBillTo3, SubLineInterfaceDate3, SubLineAmount3, SubLineBillFrom4, SubLineBillTo4, SubLineInterfaceDate4, SubLineAmount4, SubLineBillFrom5, SubLineBillTo5, SubLineInterfaceDate5, SubLineAmount5, SubLineBillFrom6, SubLineBillTo6, SubLineInterfaceDate6, SubLineAmount6, SubLineBillFrom7, SubLineBillTo7, SubLineInterfaceDate7, SubLineAmount7, SubLineBillFrom8, SubLineBillTo8, SubLineInterfaceDate8, SubLineAmount8, SubLineBillFrom9, SubLineBillTo9, SubLineInterfaceDate9, SubLineAmount9, SubLineBillFrom10, SubLineBillTo10, SubLineInterfaceDate10, SubLineAmount10, SubLineBillFrom11, SubLineBillTo11, SubLineInterfaceDate11, SubLineAmount11, SubLineBillFrom12, SubLineBillTo12, SubLineInterfaceDate12, SubLineAmount12, SoftwareKey, SoftwareKeyEffectiveDate, SoftwareKeyExpirationDate, EntitlementExpirationDate,
        RQSID, ESDLFlag, MediaType, LicenseModel, LicenseStartDate, LicenseEndDate, CITVendor, MDMProductIdentifier1, MDMProductDescriptionX, MDMSolutionIdentifierX, MDMSolutionDescriptionX, CRBReferenceNumber, CLEID, IBPackageID, IBSubpackageID, PriceChangeReasonCode, PriceChangeDateQLID
    }

    override fun processImportFile(
        modifiedBy: String,
        importFile: File,
        summaryFile: File,
        fileId: String
    ): ImportExecutionResponse {
        var successCount = 0
        var failedCount = 0
        val startTimeStamp = LocalDateTime.now()

        importFile.bufferedReader().use { inBufferedReader ->
            summaryFile.bufferedWriter().use { outBufferedWriter ->
                prepareSummaryHeader(inBufferedReader, outBufferedWriter, 1) //To Skip Source Headers & write

                CSVParser(
                    inBufferedReader,
                    CSVFormat.Builder.create().setHeader(MCNHeaders::class.java).build()
                ).use { csvParser ->
                    CSVPrinter(outBufferedWriter, CSVFormat.Builder.create().build()).use { csvPrinter ->

                        for (csvRecord in csvParser) {
                            var executionStatus = false
                            var executionSummary = "N/A"
                            try {
                                val headerAgreementId = csvRecord.get(HeaderAgreementID)
                                val contractCategory = csvRecord.get(HeaderContractCategory)
                                val contractNbr = csvRecord.get(HeaderContractNumber)
                                val contractModifier = csvRecord.get(HeaderContractModifier)
                                val contractStartDate = csvRecord.get(HeaderStartDate).toLocalDateTime()
                                val contractEndDate = csvRecord.get(HeaderEndDate).toLocalDateTime()
                                val contractStatus = ContractStatus.valueOf(csvRecord.get(HeaderStatus).toUpperCase())

                                val customerNbr = csvRecord.get(HeaderCustomerNumber)
                                val customerName = csvRecord.get(HeaderCustomerName)

                                val serviceType = csvRecord.get(ServiceType)
                                val serviceNbr = csvRecord.get(ServiceNameNbr)
                                val serviceStatus = csvRecord.get(ServiceStatus)
                                val serviceStartDate = csvRecord.get(ServiceStartDate)
                                val serviceEndDate = csvRecord.get(ServiceEndDate)

                                val subLineProductId = csvRecord.get(SubLineNameProductId)
                                val subLineStatus = csvRecord.get(SubLineStatus)
                                val subLineSerialNbr = csvRecord.get(SubLineSerialNumber)
                                val subLineItemInstanceNbr = csvRecord.get(SubLineItemInstanceNumber)
                                val subLineExternalRefNbr = csvRecord.get(SubLineExternalReferenceNumber)
                                val subLineInstalledSiteNbr = csvRecord.get(SubLineInstalledAtInIB)
                                val subLineStartDate = csvRecord.get(SubLineStartDate).toLocalDateTime()
                                val subLineEndDate = csvRecord.get(SubLineEndDate).toLocalDateTime()
                                val subLineTerminationDate = csvRecord.get(SubLineTerminationDate)
                                val subLinePreviousCustomerNbr = csvRecord.get(SubLinePreviousCustomerNumber)
                                val subLinePreviousSiteNbr = csvRecord.get(SubLinePreviousSiteNumber)
                                val softwareKeyId = csvRecord.get(SoftwareKey)

                                val contractRecord = ContractRecord(
                                    contractNbr = contractNbr,
                                    customerNbr = customerNbr,
                                    ncrId = headerAgreementId,
                                    contractStatus = contractStatus,
                                    contractStartDate = contractStartDate.toLocalDate(),
                                    contractEndDate = contractEndDate.toLocalDate(),
                                    serviceNbr = serviceNbr,
                                    subLineProductId = subLineProductId,
                                    subLineStatus = subLineStatus,
                                    subLineSerialNbr = subLineSerialNbr,
                                    subLineItemInstanceNbr = subLineItemInstanceNbr,
                                    subLineExternalRefNbr = subLineExternalRefNbr,
                                    subLineInstalledSiteNbr = subLineInstalledSiteNbr,
                                    subLineStartDate = subLineStartDate.toLocalDate(),
                                    subLineEndDate = subLineEndDate.toLocalDate(),
                                    subLineTerminationDate = subLineTerminationDate,
                                    subLinePreviousCustomerNbr = subLinePreviousCustomerNbr,
                                    subLinePreviousSiteNbr = subLinePreviousSiteNbr,
                                    softwareKeyId = softwareKeyId
                                )

                                if (validateRecord(contractRecord)) {
                                    val customer =
                                        customerRepository.findByCustomerNbr(contractRecord.customerNbr!!).get()
                                    val asset =
                                        assetRepository.findByItemInstance(contractRecord.subLineItemInstanceNbr!!)
                                            ?: throw DataIntegrityViolationException("Asset[SubLine ItemInstanceNbr: ${contractRecord.subLineItemInstanceNbr} does not exist")

                                    val contract = contractRepository.findByContractNbr(contractRecord.contractNbr!!)
                                    if (contract == null) {
                                        val contractId = UUID.randomUUID().toString()
                                        contractService.onLedgerContractCreateUpdate(
                                            contractRecord.toModel(
                                                id = contractId,
                                                createdBy = modifiedBy,
                                                customer = customer,
                                                fileId = fileId,
                                                contractAssets = mutableSetOf(asset),
                                                entitlements = mutableSetOf(
                                                    Entitlement(
                                                        serviceNbr = contractRecord.serviceNbr,
                                                        contractId = contractId
                                                    )
                                                )
                                            ), contractId
                                        )
                                    }
                                    executionStatus = true
                                    successCount++
                                } else {
                                    failedCount++
                                }
                            } catch (e: Exception) {
                                failedCount++
                                executionSummary = "Cause: " + e.message + " # " + e.cause + e.cause?.cause
                                logger.info("Record failed: Cause: " + e.cause + " " + e.cause?.cause)
                            }
                            csvPrinter.printRecord(
                                *csvRecord.toList().toTypedArray(),
                                (if (executionStatus) "Success" else "Fail"),
                                executionSummary
                            )
                        }
                    }
                }
            }
        }

        return ImportExecutionResponse(
            FileUploadStatus.Completed,
            successCount,
            failedCount,
            startTimeStamp,
            Duration.between(startTimeStamp, LocalDateTime.now()).toMillis(),
            FileUploadStatus.Completed.name
        )
    }

    private fun validateRecord(contractRecord: ContractRecord): Boolean {
        val errorMessage = StringBuilder()
        try {
            if (contractRecord.contractNbr.isNullOrBlank()) {
                errorMessage.append(" # Contract Nbr field can't be left blank")
            }

            if (contractRecord.customerNbr.isNullOrBlank()) {
                errorMessage.append(" # customerNbr field can't be left blank")
            } else if (cachingService.getCustomerCache(contractRecord.customerNbr!!) == null) {
                errorMessage.append(" # CustomerNbr doesn't exist. Try creating Customer first.")
            }

            if (contractRecord.subLineInstalledSiteNbr.isNullOrBlank()) {
                errorMessage.append(" # SubLine Installed SiteNbr field can't be left blank")
            } else if (!contractRecord.customerNbr.isNullOrBlank()
                && cachingService.getCustomerSiteCache(contractRecord.customerNbr!!)
                    ?.first { it.siteNbr == contractRecord.subLineInstalledSiteNbr } == null
            ) {
                errorMessage.append(" # SubLine Installed SiteNbr doesn't exist. Try creating Site first.")
            }

            if (contractRecord.contractStatus == null) {
                errorMessage.append(" # Contract Status field can't be left blank")
            }

            if (contractRecord.contractNbr.isNullOrBlank()) {
                errorMessage.append(" # Contract Nbr field can't be left blank")
            }

            if (contractRecord.contractStartDate == null) {
                errorMessage.append(" # Contract Header StartDate field can't be left blank")
            }

            if (contractRecord.contractEndDate == null) {
                errorMessage.append(" # Contract Header EndDate field can't be left blank")
            }

            if (contractRecord.serviceNbr == null) {
                errorMessage.append(" # Contract ServiceName/Nbr field can't be left blank")
            }

            if (contractRecord.subLineItemInstanceNbr == null) {
                errorMessage.append(" # SubLine ItemInstanceNbr field can't be left blank")
            }

            if (contractRecord.subLineProductId == null) {
                errorMessage.append(" # SubLine Name/ProductId field can't be left blank")
            }

            if (contractRecord.subLineStatus == null) {
                errorMessage.append(" # SubLineStatus field can't be left blank")
            }

            if (contractRecord.subLineStartDate == null) {
                errorMessage.append(" # SubLine StartDate field can't be left blank")
            }

            if (contractRecord.subLineEndDate == null) {
                errorMessage.append(" # SubLine StartDate field can't be left blank")
            }

        } catch (e: Exception) {
            throw RecordValidationFailedException(" # Record validation failed")
        }

        if (errorMessage.isNotBlank()) {
            throw RecordValidationFailedException(errorMessage.toString())
        }
        return true
    }

}