package com.r3.ncr.api.service.import.cfs

import com.r3.ncr.api.exception.RecordValidationFailedException
import com.r3.ncr.api.extensions.*
import com.r3.ncr.api.model.Asset
import com.r3.ncr.api.model.AssetServicesRaw
import com.r3.ncr.api.model.ContractAssets
import com.r3.ncr.api.model.Entitlement
import com.r3.ncr.api.model.enum.AccountSiteStatus
import com.r3.ncr.api.model.enum.ServiceStatus
import com.r3.ncr.api.service.import.BaseBulkImporter
import com.r3.ncr.api.service.import.ImportFieldValidation.*
import com.r3.ncr.api.service.import.data.ContractRecord
import com.r3.ncr.api.service.import.cfs.MCNExtractBulkImporterBase.ExecutionStatus
import com.r3.ncr.cordapp.states.ServiceCategory
import com.r3.ncr.cordapp.states.asset.AssetServiceStatus
import com.r3.ncr.cordapp.states.asset.IBStatus
import com.r3.ncr.cordapp.states.contract.ContractCategory
import com.r3.ncr.cordapp.states.contract.ContractStatus
import org.apache.commons.csv.CSVRecord
import java.time.LocalDate
import java.time.LocalDateTime

abstract class MCNExtractBulkImporterBase: BaseBulkImporter() {

    protected enum class MCNHeaders {
        SelectionCheck, HeaderFlexField1, HeaderFlexField2, HeaderAgreementStartDate, HeaderAgreementEndDate, HeaderHoldReason, HeaderContractSubType, HeaderAgreementID, HeaderNewForNewDuration, HeaderGSACODE, HeaderFinalPriceModifier, HeaderMigrationContractNumber, HeaderTerminationReasonApproval, HeaderOfferPortfolio, InvoiceZeroAmounts, HeaderSuspendCredits, HeaderCountryCode, HeaderContractCategory, HeaderContractNumber, HeaderContractModifier, HeaderStartDate, HeaderEndDate, HeaderExtendedAmount, HeaderCurrency, HeaderStatus, HeaderShortDescription, HeaderCustomerNumber, HeaderCustomerName, HeaderContactRole, HeaderContactName, HeaderBillTo, HeaderPriceList, HeaderPaymentTerms, HeaderInvoicingRule, HeaderBillingPeriod, HeaderBillingStreamDuration, HeaderBillingStreamPeriod, HeaderOffset, HeaderTransactionType, HeaderARInterfaced, HeaderHoldBilling, HeaderPONumber, HeaderConversionRateType, IsHeaderTaxExempt, HeaderRenewalProcess, HeaderRenewalPricingMethod, HeaderRenewalRenewUpTo, HeaderRenewalMarkUp, HeaderTerminationDate, HeaderDateRenewed, HeaderContractGroup, HeaderDescription, HeaderComments, ServiceTerminationDate, ServicePackageId, ServiceSubPackageId, ServiceLevelFlexField6, ServiceLevelFlexField7, ServiceLevelFlexField8, ServiceLevelFlexField9, ServiceLevelFlexField10, ServiceLevelFlexField11, ServiceLevelFlexField12, ServiceLevelFlexField14, ServiceLevelFlexField15, ServiceTerminationReasonApproval, ServiceLineNumber, ServiceType, IsServiceExempt, ServiceNameNbr, ServiceLineRefPO, ServiceBillTo, ServiceShipTo, ServiceShipToName, ServiceShipToAddress, ServiceCity, Routing, ReverseLogistics, SourcingLocation, ServiceState, ServiceZip, ServiceStoreNumber, ServiceCustomerContactRole, ServiceCustomerContactName, ServiceInvoiceText, ServiceStatus, ServiceStartDate, ServiceEndDate, ServiceRenewalType, ServiceRevenueDistribution1, ServicePercent1, ServiceRevenueDistribution2, ServicePercent2, MDMProductIdentifier, MDMProductDescription, MDMSolutionIdentifier, MDMSolutionDescription, SubLineDescriptiveFlexField1, SubLineDescriptiveFlexField2, SubLineDescriptiveFlexField3, SubLineDescriptiveFlexField4, SubLineWarrantyExpirationReasonCode, SubLineDescriptiveFlexField6, SubLineDescriptiveFlexField7, SubLineDescriptiveFlexField8, SubLineDescriptiveFlexField9, ServicedQuantity, SubLineDescriptiveFlexField11, SubLineDescriptiveFlexField12, SubLineTerminationReasonApproval, SubLineServiceOrderID, SubLineServicesOMOrderLine, SubLineNumber, SubLineCoveredLevel, SubLinePreviousProductID, SubLineNameProductId, SubLineStatus, SubLinePreviousSerialNumber, SubLineSerialNumber, SubLineDescription, SubLineItemInstanceNumber, SubLineIBProductStatus, SubLineExternalReferenceNumber, SubLineInstalledAtInIB, SubLineWOTQuoteNumber, SubLineSalesOrderNumber, SubLineSPOTIDFromIB, SubLineSecurityRiskFromIB, SubLineServiceTagFromIB, SubLinePONumber, SubLineStartDate, SubLineEndDate, SubLineTerminationDate, SubLineRenewalType, SubLineInvoiceText, SubLineMoveToSite, SubLineMoveToCustomer, SubLineMoveToDate, SubLinePreviousCustomerNumber, SubLinePreviousSiteNumber, SubLineUnitPrice, SubLineSubtotal, ServiceTaxStatus, ServiceTaxCode, SubLineInvoicingRule, SubLineAccountingRule, SubLineBillFrom1, SubLineBillTo1, SubLineInterfaceDate1, SubLineAmount1, SubLineBillFrom2, SubLineBillTo2, SubLineInterfaceDate2, SubLineAmount2, SubLineBillFrom3, SubLineBillTo3, SubLineInterfaceDate3, SubLineAmount3, SubLineBillFrom4, SubLineBillTo4, SubLineInterfaceDate4, SubLineAmount4, SubLineBillFrom5, SubLineBillTo5, SubLineInterfaceDate5, SubLineAmount5, SubLineBillFrom6, SubLineBillTo6, SubLineInterfaceDate6, SubLineAmount6, SubLineBillFrom7, SubLineBillTo7, SubLineInterfaceDate7, SubLineAmount7, SubLineBillFrom8, SubLineBillTo8, SubLineInterfaceDate8, SubLineAmount8, SubLineBillFrom9, SubLineBillTo9, SubLineInterfaceDate9, SubLineAmount9, SubLineBillFrom10, SubLineBillTo10, SubLineInterfaceDate10, SubLineAmount10, SubLineBillFrom11, SubLineBillTo11, SubLineInterfaceDate11, SubLineAmount11, SubLineBillFrom12, SubLineBillTo12, SubLineInterfaceDate12, SubLineAmount12, SoftwareKey, SoftwareKeyEffectiveDate, SoftwareKeyExpirationDate, EntitlementExpirationDate, RQSID, ESDLFlag, MediaType, LicenseModel, LicenseStartDate, LicenseEndDate, CITVendor, MDMProductIdentifier1, MDMProductDescriptionX, MDMSolutionIdentifierX, MDMSolutionDescriptionX, CRBReferenceNumber, CLEID, IBPackageID, IBSubpackageID, PriceChangeReasonCode, PriceChangeDateQLID, CoverageCode
    }

    enum class ExecutionStatus(val value: String) {
        INSERTED("Record Accepted"),
        UPDATE("Record Updated"),
        FAILED("Record Fail"),
        SKIPPED("Record Skipped")
    }

    protected fun createContractRecord(csvRecord: CSVRecord): ContractRecord {
        val headerAgreementId = csvRecord.get(MCNHeaders.HeaderAgreementID)
        val country = csvRecord.get(MCNHeaders.HeaderCountryCode)
        val contractNbr = csvRecord.get(MCNHeaders.HeaderContractNumber)
        val contractModifier = csvRecord.get(MCNHeaders.HeaderContractModifier)
        val contractCategory = csvRecord.get(MCNHeaders.HeaderContractCategory)
        val contractStartDate = csvRecord.get(MCNHeaders.HeaderStartDate)
        val contractEndDate = csvRecord.get(MCNHeaders.HeaderEndDate)
        val contractStatus = csvRecord.get(MCNHeaders.HeaderStatus).uppercase()
        val customerNbr = csvRecord.get(MCNHeaders.HeaderCustomerNumber)
        val serviceNbr = csvRecord.get(MCNHeaders.ServiceNameNbr)
        val serviceLineNbr = csvRecord.get(MCNHeaders.ServiceLineNumber)
        val serviceStatus = csvRecord.get(MCNHeaders.ServiceStatus).uppercase()

        val subLineProductId = csvRecord.get(MCNHeaders.SubLineNameProductId)
        val subLineNbr = csvRecord.get(MCNHeaders.SubLineNumber)
        val subLineDescription = csvRecord.get(MCNHeaders.SubLineDescription)
        val subLineStatus = csvRecord.get(MCNHeaders.SubLineStatus).uppercase()
        val subLineSerialNbr = csvRecord.get(MCNHeaders.SubLineSerialNumber)
        val subLineItemInstanceNbr = csvRecord.get(MCNHeaders.SubLineItemInstanceNumber)
        val subLineExternalRefNbr = csvRecord.get(MCNHeaders.SubLineExternalReferenceNumber)
        val subLineInstalledSiteNbr = csvRecord.get(MCNHeaders.SubLineInstalledAtInIB)
        val subLineStartDate = csvRecord.get(MCNHeaders.SubLineStartDate)
        val subLineEndDate = csvRecord.get(MCNHeaders.SubLineEndDate)
        val subLineTerminationDate = csvRecord.get(MCNHeaders.SubLineTerminationDate)
        val subLinePreviousCustomerNbr = csvRecord.get(MCNHeaders.SubLinePreviousCustomerNumber)
        val subLinePreviousSiteNbr = csvRecord.get(MCNHeaders.SubLinePreviousSiteNumber)
        val softwareKeyId = csvRecord.get(MCNHeaders.SoftwareKey)
        val coverageCode = csvRecord.get(MCNHeaders.CoverageCode)
        val serviceTerminationDate = csvRecord.get(MCNHeaders.ServiceTerminationDate)
        val subLineServiceOrderID = csvRecord.get(MCNHeaders.SubLineServiceOrderID)
        val annualRate = csvRecord.get(MCNHeaders.SubLineUnitPrice)
        val unitPrice = csvRecord.get(MCNHeaders.SubLineSubtotal)
        val currency = csvRecord.get(MCNHeaders.HeaderCurrency)
        val siteId = csvRecord.get(MCNHeaders.ServiceShipTo)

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
            subLineServiceOrderId = subLineServiceOrderID,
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
            coverageCode = coverageCode,
            unitPrice = unitPrice,
            currency = currency,
            siteId = siteId
        )
        return contractRecord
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

    protected fun determineContractStatus(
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

    protected fun determineServiceStatus(
        serviceStatusString: String,
        startDate: String?,
        endDate: String
    ): ServiceStatus {
        val statusFromString = enumStatusValueOfOrNull(serviceStatusString, ServiceStatus.OTHER)
        val status = when (statusFromString) {
            ServiceStatus.ACTIVE -> ServiceStatus.ACTIVE
            ServiceStatus.HOLD -> ServiceStatus.ACTIVE
            ServiceStatus.ENTERED -> ServiceStatus.ACTIVE
            else -> statusFromString
        }
        val startDateValid = if (startDate.isNullOrEmpty()) true else startDate.toLocalDateTime().toLocalDate()
            .isBeforeOrEqual(LocalDate.now())
        val endDateValid = endDate.toLocalDateTime().toLocalDate().isAfterOrEqual(LocalDate.now())
        return if (status != ServiceStatus.ACTIVE) {
            status!!
        } else if (!startDateValid) {
            ServiceStatus.OTHER
        } else if (!endDateValid) {
            ServiceStatus.EXPIRED
        } else {
            status
        }
    }

    protected fun getChanges(contractRecord: ContractRecord, asr: AssetServicesRaw): Pair<Boolean, String> {
        var isUpdate = false;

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

    protected fun isServiceExpiredOrTerminated(sublineStatus: String): Boolean =
        (sublineStatus == ServiceStatus.TERMINATED.name
                || sublineStatus == ServiceStatus.EXPIRED.name)

    protected fun hasSubLineEndDatePassed(subLineEndDate: String?): Boolean =
        !subLineEndDate.isNullOrBlank() && subLineEndDate.toLocalDateTime().toLocalDate().isBefore(LocalDate.now())

    protected fun createEntitlement(
        contractRecord: ContractRecord, entitlementStatus: ServiceStatus, modifiedBy: String, asset: Asset
    ): Entitlement{
        return Entitlement(
            assetId = asset,
            subLineNbr = contractRecord.subLineNbr,
            serviceNbr = contractRecord.serviceNbr,
            siteId = contractRecord.siteId,
            startDate = contractRecord.subLineStartDate?.toLocalDateTime()?.toLocalDate(),
            endDate = contractRecord.subLineEndDate?.toLocalDateTime()?.toLocalDate(),
            coverage = contractRecord.coverageCode,
            unitPrice = contractRecord.unitPrice?.toFloatOrNull(),
            serviceCategory = if (contractRecord.category == ContractCategory.WARRANTY) ServiceCategory.WARRANTY else ServiceCategory.SERVICE,
            serviceStatus = entitlementStatus,
            isactive = entitlementStatus == ServiceStatus.ACTIVE,
            createdBy = modifiedBy,
            updatedBy = modifiedBy,
            terminationDate = if (!contractRecord.subLineTerminationDate.isNullOrBlank()) contractRecord.subLineTerminationDate.toLocalDateTime()
                .toLocalDate() else null,
        )
    }

    protected fun createContractAsset(
        assetId: String, itemInstance: String, subLineEndDate: String?, entitlementStatus: ServiceStatus, fileId: String
    ): ContractAssets{
        return ContractAssets(
            assetId = assetId,
            itemInstanceNbr = itemInstance,
            status = enumValueOfOrNull(
                entitlementStatus.name,
                AssetServiceStatus.OTHER
            ),
            endDate = subLineEndDate?.toLocalDateTime()
                ?.toLocalDate(),
            fileId = fileId,
            recent = true,
            isactive = true
        )
    }

    protected fun validateCSVRecord(contractRecord: ContractRecord) {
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


        } catch (e: Exception) {
            throw RecordValidationFailedException(" # Record validation failed. " + errorMessage + e.formatMessage())
        }

        if (errorMessage.isNotBlank()) {
            throw RecordValidationFailedException(errorMessage.toString())
        }
    }
}

data class ExecutionResult(
    val executionStatus: ExecutionStatus,
    val executionSummary: StringBuilder,
    val csvRecord: CSVRecord
)

data class BatchRecord(
    val csvRecord: CSVRecord,
    val contractRecord: ContractRecord
)

data class ExecutionStats(
    var successCount: Int,
    var failedCount: Int,
    val startTimeStamp: LocalDateTime
)

//interface AssetCache {
//    fun getId(): String
//    fun getItemInstance(): String
//    fun getIbStatus(): IBStatus
//    fun getNcrSiteId(): String
//}

interface CustomerSiteCache{
    fun getCustomerNbr(): String
    fun getNcrSiteId(): String
    fun getAccountSiteStatusCd(): AccountSiteStatus?
}