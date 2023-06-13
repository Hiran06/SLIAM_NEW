package com.r3.ncr.api.service.import

import com.r3.ncr.api.client.dto.toAssetData
import com.r3.ncr.api.dto.ImportExecutionResponse
import com.r3.ncr.api.enums.FileUploadStatus
import com.r3.ncr.api.exception.RecordValidationFailedException
import com.r3.ncr.api.extensions.formatMessage
import com.r3.ncr.api.extensions.toLocalDateTime
import com.r3.ncr.api.model.Entitlement
import com.r3.ncr.api.model.enum.AssetType
import com.r3.ncr.api.repository.AssetRepository
import com.r3.ncr.api.repository.CustomerRepository
import com.r3.ncr.api.repository.SiteRepository
import com.r3.ncr.api.service.AssetService
import com.r3.ncr.api.service.import.AssetInstallBaseExtractBulkImporter.AssetInstallBaseHeader.*
import com.r3.ncr.api.service.import.data.AssetRecord
import com.r3.ncr.api.service.import.data.toModel
import com.r3.ncr.api.service.import.data.toUpdatedModel
import com.r3.ncr.cordapp.states.asset.AssetStatus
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
class AssetInstallBaseExtractBulkImporter(
    private val assetService: AssetService,
    private val assetRepository: AssetRepository,
    private val customerRepository: CustomerRepository,
    private val siteRepository: SiteRepository
) : BaseBulkImporter() {

    private val logger: Logger = LoggerFactory.getLogger(this::class.java)

    private enum class AssetInstallBaseHeader {
        ItemInstance, ItemProductId, ItemDescription, ReleaseNumber, Country, OrganizationName, LastVersionLabel, VersionLabelDate, ExternalReference, SerialNumber,
        PreviousSerialNumber, PreviousProductID, Status, Quantity, StartDate, StartTime, ShippedOnDate, ShippedOnTime, EndDate, EndTime, ReturnByDate, ReturnByTime,
        ActualReturnDate, ActualReturnTime, PartyName, PartyNumber, AccountNumber, CurrentLocationSiteNumber, CurrentLocationAddress, InstalledAtSiteNumber, InstalledAtAddress,
        InstalledDate, InstalledTime, SalesOrderNumber, SalesOrderLine, SalesOrderDate, OMInvoiceDate, PurchaseOrderNumber, BOMEnabled, IBTrackable, Sellable, InventoryTrackable,
        Shippable, SWUpgradeFlag, IPPProductTypeIndicator, ServiceableProduct, SubscriptionProductIndicator, ServiceTag, ContractReference, WarrantyCode, WarrantyEffectiveDate,
        WarrantyExpirationDate, WOTQuoteNumber, MoveToSite, MoveToCustomer, MoveToDate, ProjectSiteID, SPOTId, OrderType, SystemName, IPPOrderNumber, IPPOrderNumberShipSet,
        SRNSystemRegistrationNumber, HSRLegacyProductID, HSRLegacyPartyNumber, HSRLegacySiteNumber, SoftwareKeyNumber, SoftwareKeyEffectiveDate, SoftwareKeyExpirationDate,
        EntitlementExpirationDate, RQSID, ServiceTier, PreviousCustomerNumber, PreviousSiteNumber, ESDLFlag, MediaType, LicenseModel, LicenseStartDate, LicenseEndDate,
        CITVendor, MDMProductIdentifier, MDMProductDescription, MDMSolutionIdentifer, MDMSolutionDescription, PackageID, SubPackageID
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

                CSVParser(inBufferedReader, CSVFormat.Builder.create().setHeader(AssetInstallBaseHeader::class.java).build()).use { csvParser ->
                    CSVPrinter(outBufferedWriter, CSVFormat.Builder.create().build()).use { csvPrinter ->
                        for (csvRecord in csvParser) {
                            var executionStatus = false
                            var executionSummary = "N/A"
                            try {
                                val itemInstanceNbr = csvRecord.get(ItemInstance)
                                val productId = csvRecord.get(ItemProductId)
                                val assetDescription = csvRecord.get(ItemDescription)
                                val externalRefNbr = csvRecord.get(ExternalReference)
                                val serialNbr = csvRecord.get(SerialNumber)
                                val customerNbr = csvRecord.get(PartyNumber)
                                val currentSiteNbr = csvRecord.get(CurrentLocationSiteNumber)

                                val installedAtAddress = csvRecord.get(InstalledAtAddress)
                                val installedTs = if (!csvRecord.get(InstalledDate).isNullOrBlank()) csvRecord.get(
                                    InstalledDate
                                ).toLocalDateTime(arrayOf("dd-MMM-yyyy")) else null

                                val serviceTag = csvRecord.get(ServiceTag)
                                val softwareKeyNbr = csvRecord.get(SoftwareKeyNumber)
                                val previousCustomerNbr = csvRecord.get(PreviousCustomerNumber)
                                val previousSiteNbr = csvRecord.get(PreviousSiteNumber)

                                val assetRecord = AssetRecord(
                                    assetType = AssetType.ATM,
                                    itemInstanceNbr = itemInstanceNbr,
                                    productId = productId,
                                    serialNbr = serialNbr,
                                    assetDescription = assetDescription,
                                    softwareKeyId = softwareKeyNbr,
                                    externalRefNbr = externalRefNbr,
                                    customerNbr = customerNbr,
                                    siteNbr = currentSiteNbr,
                                    serviceTag = serviceTag,
                                    installedAtAddress = installedAtAddress,
                                    installedTs = installedTs,
                                    previousCustomerNbr = previousCustomerNbr,
                                    previousSiteNbr = previousSiteNbr
                                )

                                if (validateRecord(assetRecord)) {
                                    val customer = customerRepository.findByCustomerNbr(assetRecord.customerNbr!!)
                                        ?: throw DataIntegrityViolationException("Customer either deleted or doesn't exists with customerNbr ${assetRecord.customerNbr}")
                                    val site = siteRepository.findByNcrSiteId(assetRecord.siteNbr!!)
                                    val asset = assetRepository.findByItemInstance(itemInstanceNbr)
                                    if (asset != null) {
                                        val updatedAsset = asset.toUpdatedModel(
                                            modifiedBy = modifiedBy,
                                            status = AssetStatus.Updated,
                                            assetRecord = assetRecord,
                                            updatedCustomer = customer,
                                            updatedSite = site,
                                            fileId = fileId
                                        )
                                        assetService.onLedgerAssetCreateUpdate(
                                            updatedAsset.toAssetData(),
                                            updatedAsset,
                                            asset.id!!
                                        )
                                    } else {
                                        val assetId = UUID.randomUUID().toString()
                                        val entitlementSet =
                                            assetRecord.services.map { Entitlement(serviceNbr = it, assetId = assetId) }
                                                .toMutableSet()
                                        val assetModel = assetRecord.toModel(
                                            assetId,
                                            modifiedBy,
                                            AssetStatus.Initialized,
                                            customer,
                                            site!!,
                                            entitlementSet,
                                            fileId
                                        )
                                        assetService.onLedgerAssetCreateUpdate(assetModel.toAssetData(), assetModel, assetModel.id!!)
                                    }

                                    executionStatus = true
                                    successCount++
                                } else {
                                    failedCount++
                                }
                            } catch (e: Exception) {
                                failedCount++
                                executionSummary = "Cause: " + e.message + " # " + e.cause + e.cause?.cause
                                logger.warn("Record failed: Cause: " + e.formatMessage())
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

    private fun validateRecord(assetRecord: AssetRecord): Boolean {
        val errorMessage = StringBuilder()
        try {
            if (assetRecord.itemInstanceNbr.isNullOrBlank()) {
                errorMessage.append(" # Serial Nbr field can't be left blank")
            }

            if (assetRecord.productId.isNullOrBlank()) {
                errorMessage.append(" # Serial Nbr field can't be left blank")
            }

            if (!assetRecord.customerNbr.isNullOrBlank() && customerRepository.findByCustomerNbr(assetRecord.customerNbr!!) == null) {
                errorMessage.append(" # Customer Nbr ${assetRecord.customerNbr} is not available. Try uploading Customer datasheet first")
            }

            if (!assetRecord.siteNbr.isNullOrBlank() && siteRepository.findByNcrSiteId(assetRecord.siteNbr!!) == null) {
                errorMessage.append(" # NCR Site Id ${assetRecord.siteNbr} is not available. Try uploading Site datasheet first")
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