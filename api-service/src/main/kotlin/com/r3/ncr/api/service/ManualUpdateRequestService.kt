package com.r3.ncr.api.service

import com.r3.ncr.api.dto.ManualUpdateRequestCPDto
import com.r3.ncr.api.dto.ManualUpdateRequestDto
import com.r3.ncr.api.dto.ManualUpdateStatusCountsDto
import com.r3.ncr.api.dto.ManualUpdateStatusUpdateDto
import com.r3.ncr.api.model.Asset
import com.r3.ncr.api.model.ManualUpdateRequest
import com.r3.ncr.api.model.enum.AccountSiteStatus
import com.r3.ncr.api.model.enum.ManualUpdateAction
import com.r3.ncr.api.model.enum.ManualUpdateStatus
import com.r3.ncr.api.repository.AssetRepository
import com.r3.ncr.api.repository.EntitlementRepository
import com.r3.ncr.api.repository.ManualUpdateRequestRepository
import com.r3.ncr.api.repository.SiteRepository
import com.r3.ncr.api.repository.SuggestedEntitlementRepository
import com.r3.ncr.api.service.criteria.CriteriaSpecBuilderUtil
import com.r3.ncr.api.utils.CsvUtils
import org.apache.commons.csv.CSVFormat
import org.apache.commons.csv.CSVPrinter
import org.slf4j.Logger
import org.slf4j.LoggerFactory
import org.springframework.data.domain.Page
import org.springframework.data.domain.PageRequest
import org.springframework.data.domain.Sort
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.io.StringWriter
import java.time.LocalDate

interface ManualUpdateRequestService {
    fun createManualUpdateRequest(request: ManualUpdateRequestDto, requesterEmail: String?): String
    fun listManualUpdateRequests(page: Int, size: Int, sortBy: String?, sortOrder: String?, filters: Map<String, String>): Page<ManualUpdateRequestCPDto>
    fun exportManualUpdateRequests(sortBy: String?, sortOrder: String?, filters: Map<String, String>): String
    fun updateManualUpdateRequestStatus(update: ManualUpdateStatusUpdateDto): String
    fun getManualUpdateRequestStatusCounts(): ManualUpdateStatusCountsDto
}

class ManualUpdateRequestValidationException(message: String) : IllegalArgumentException(message)

@Service
open class ManualUpdateRequestServiceImpl(
    private val manualUpdateRequestRepository: ManualUpdateRequestRepository,
    private val assetRepository: AssetRepository,
    private val entitlementRepository: EntitlementRepository,
    private val suggestedEntitlementRepository: SuggestedEntitlementRepository,
    private val siteRepository: SiteRepository,
) : ManualUpdateRequestService {

    private val logger: Logger = LoggerFactory.getLogger(this::class.java)

    companion object {
        const val REQUESTER_NOTE_MIN_LENGTH = 5
        const val REQUESTER_NOTE_MAX_LENGTH = 500
        const val MAX_PAGE_SIZE = 100
        const val DEFAULT_SORT_FIELD = "requestDate"
        val EXPORT_HEADERS = listOf(
            "Customer Nbr", "Customer Name", "Product Id", "Serial Nbr", "Service Tag", "Requester",
            "Request Date", "Requester Note", "Action Type", "Current Site Nbr", "New Site Nbr", "Status",
            "Close Date", "Close Notes"
        )
    }

    @Transactional(readOnly = true)
    override fun listManualUpdateRequests(page: Int, size: Int, sortBy: String?, sortOrder: String?, filters: Map<String, String>): Page<ManualUpdateRequestCPDto> {
        if (page < 0) {
            throw ManualUpdateRequestValidationException("Page must be 0 or greater.")
        }
        if (size !in 1..MAX_PAGE_SIZE) {
            throw ManualUpdateRequestValidationException("Size must be between 1 and $MAX_PAGE_SIZE.")
        }
        val sort = buildSort(sortBy, sortOrder)

        return manualUpdateRequestRepository.findAll(
            CriteriaSpecBuilderUtil.buildManualUpdateRequestSpecification(filters),
            PageRequest.of(page, size, sort)
        ).map { it.toCPDto() }
    }

    @Transactional(readOnly = true)
    override fun exportManualUpdateRequests(sortBy: String?, sortOrder: String?, filters: Map<String, String>): String {
        val sort = buildSort(sortBy, sortOrder)
        val rows = manualUpdateRequestRepository.findAll(
            CriteriaSpecBuilderUtil.buildManualUpdateRequestSpecification(filters),
            sort
        ).map { it.toCPDto() }

        val writer = StringWriter()
        CSVPrinter(writer, CSVFormat.Builder.create().build()).use { csvPrinter ->
            csvPrinter.printRecord(EXPORT_HEADERS)
            rows.forEach { row ->
                csvPrinter.printRecord(
                    listOf(
                        row.customerNbr, row.customerName, row.productId, row.serialNbr, row.serviceTag,
                        row.requester, row.requestDate, row.requesterNote, row.actionType, row.currentSiteNbr,
                        row.newSiteNbr, row.status, row.closeDate, row.closeNotes
                    ).map { CsvUtils.escapeAndSanitizeCsvField(it?.toString()) }
                )
            }
            csvPrinter.flush()
        }
        return writer.toString()
    }

    @Transactional
    override fun updateManualUpdateRequestStatus(update: ManualUpdateStatusUpdateDto): String {
        val newStatus = ManualUpdateStatus.entries.firstOrNull { it.name == update.status?.name }
            ?: throw ManualUpdateRequestValidationException("Unsupported status: ${update.status}.")
        val isClosing = newStatus == ManualUpdateStatus.Completed || newStatus == ManualUpdateStatus.Canceled
        val closeNotes = update.closeNotes?.trim()
        if (isClosing) {
            if (closeNotes.isNullOrEmpty()) {
                throw ManualUpdateRequestValidationException("Close notes are required to complete or cancel a manual update request.")
            }
            if (closeNotes.length !in REQUESTER_NOTE_MIN_LENGTH..REQUESTER_NOTE_MAX_LENGTH) {
                throw ManualUpdateRequestValidationException(
                    "Close notes must be between $REQUESTER_NOTE_MIN_LENGTH and $REQUESTER_NOTE_MAX_LENGTH characters."
                )
            }
        }
        val existing = manualUpdateRequestRepository.findById(update.id!!).orElseThrow {
            ManualUpdateRequestValidationException("Manual update request doesn't exist for Id: ${update.id}")
        }
        val updated = manualUpdateRequestRepository.saveAndFlush(
            if (isClosing) {
                existing.copy(status = newStatus, closeDate = LocalDate.now(), closeNotes = closeNotes)
            } else {
                existing.copy(status = newStatus)
            }
        )
        return updated.toCPDto().id ?: ""
    }

    @Transactional(readOnly = true)
    override fun getManualUpdateRequestStatusCounts(): ManualUpdateStatusCountsDto {
        val counts = manualUpdateRequestRepository.countGroupedByStatus()
            .associate { row -> (row[0] as ManualUpdateStatus).name to (row[1] as Long) }
        return ManualUpdateStatusCountsDto(
            submitted = counts[ManualUpdateStatus.Submitted.name] ?: 0,
            reviewing = counts[ManualUpdateStatus.Reviewing.name] ?: 0,
            processing = counts[ManualUpdateStatus.Processing.name] ?: 0,
            completed = counts[ManualUpdateStatus.Completed.name] ?: 0,
            canceled = counts[ManualUpdateStatus.Canceled.name] ?: 0,
            all = counts.values.sum(),
        )
    }

    private fun buildSort(sortBy: String?, sortOrder: String?): Sort {
        val direction = when (sortOrder?.uppercase()) {
            null, "", "ASC" -> Sort.Direction.ASC
            "DESC" -> Sort.Direction.DESC
            else -> throw ManualUpdateRequestValidationException("Sort order must be ASC or DESC.")
        }
        return if (sortBy.isNullOrBlank()) {
            Sort.by(Sort.Direction.DESC, DEFAULT_SORT_FIELD)
        } else {
            val path = CriteriaSpecBuilderUtil.MANUAL_UPDATE_REQUEST_FIELD_PATHS[sortBy]
                ?: throw ManualUpdateRequestValidationException("Unsupported sort field: $sortBy.")
            Sort.by(direction, path)
        }
    }

    private fun ManualUpdateRequest.toCPDto() = ManualUpdateRequestCPDto(
        id = id,
        customerNbr = asset?.customer?.customerNbr,
        customerName = asset?.customer?.customerName,
        productId = asset?.productId,
        serialNbr = asset?.serialNbr,
        serviceTag = asset?.serviceTag,
        requester = requester,
        requestDate = requestDate?.toString(),
        requesterNote = requesterNote,
        actionType = actionType?.name,
        currentSiteNbr = asset?.site?.ncrSiteId,
        newSiteNbr = newSiteNbr,
        status = status.name,
        closeDate = closeDate?.toString(),
        closeNotes = closeNotes
    )

    override fun createManualUpdateRequest(request: ManualUpdateRequestDto, requesterEmail: String?): String {
        logger.info("Creating manual update request with requester: ${request.requester}")
        
        val asset = assetRepository.findById(request.assetId?.trim().orEmpty()).orElseThrow {
            ManualUpdateRequestValidationException("Asset doesn't exist for Asset Id: ${request.assetId}")
        }
        validateRequest(request, asset)

        val manualUpdateRequest = ManualUpdateRequest(
            id = request.id,
            asset = asset,
            requesterNote = request.requesterNote?.trim(),
            actionType = ManualUpdateAction.valueOf(request.actionType!!),
            status = ManualUpdateStatus.Submitted,
            newSiteNbr = request.newSiteNbr?.trim(),
            closeDate = request.closeDate,
            closeNotes = request.closeNotes,
            requester = requesterEmail,
            requestDate = LocalDate.now()
        )

        val savedEntity = manualUpdateRequestRepository.saveAndFlush(manualUpdateRequest)
        logger.info("Manual update request created with id: ${savedEntity.id}")

        return savedEntity.id!!
    }

    private fun validateRequest(request: ManualUpdateRequestDto, asset: Asset) {
        val requesterNote = request.requesterNote?.trim()
        if (requesterNote.isNullOrEmpty()) {
            throw ManualUpdateRequestValidationException("A requester note is required to submit a manual update request.")
        }
        if (requesterNote.length !in REQUESTER_NOTE_MIN_LENGTH..REQUESTER_NOTE_MAX_LENGTH) {
            throw ManualUpdateRequestValidationException(
                "Requester note must be between $REQUESTER_NOTE_MIN_LENGTH and $REQUESTER_NOTE_MAX_LENGTH characters."
            )
        }

        val assetId = request.assetId?.trim()
        if (assetId.isNullOrBlank()) {
            throw ManualUpdateRequestValidationException("An asset ID is required to submit a manual update request.")
        }

        val actionType = request.actionType
            ?: throw ManualUpdateRequestValidationException("An action type is required to submit a manual update request.")
        when (ManualUpdateAction.valueOf(actionType)) {
            ManualUpdateAction.CANCEL -> {
                val entitlementExists = entitlementRepository.findServicesByAssetId(assetId).isNotEmpty()
                val suggestedEntitlementExists = suggestedEntitlementRepository.findSuggestedServicesByAssetId(assetId).isNotEmpty()
                if (!(entitlementExists || suggestedEntitlementExists)) {
                    throw ManualUpdateRequestValidationException(
                        "Cancel action is available only for assets in Entitled or Review Entitlements status."
                    )
                }
            }
            ManualUpdateAction.ADD -> {
                val entitlementExists = entitlementRepository.findServicesByAssetId(assetId).isNotEmpty()
                val suggestedEntitlementExists = suggestedEntitlementRepository.findSuggestedServicesByAssetId(assetId).isNotEmpty()
                if (entitlementExists || suggestedEntitlementExists) {
                    throw ManualUpdateRequestValidationException(
                        "ADD action is allowed only for \"Not Entitled\" assets"
                    )
                }
            }
            ManualUpdateAction.MOVE -> {
                val entitlementExists = entitlementRepository.findServicesByAssetId(assetId).isNotEmpty()
                val suggestedEntitlementExists = suggestedEntitlementRepository.findSuggestedServicesByAssetId(assetId).isNotEmpty()
                if (!(entitlementExists || suggestedEntitlementExists)) {
                    throw ManualUpdateRequestValidationException(
                        "Move action is available only for assets in Entitled or Review Entitlements status."
                    )
                }
                val newSiteNbr = request.newSiteNbr?.trim()?.takeIf { it.isNotEmpty() }
                    ?: throw ManualUpdateRequestValidationException("A new site number is required for this request.")

                val site = asset.customer?.customerNbr
                    ?.let { siteRepository.findByNcrSiteIdAndCustomerNbr(newSiteNbr, it) }
                    ?.takeIf { it.isactive && !it.isdeleted && it.accountSiteStatusCode != AccountSiteStatus.I }
                    ?: throw ManualUpdateRequestValidationException(
                        "New site $newSiteNbr is not an active site of the asset's customer.")

                if (site.id == asset.site?.id) {
                    throw ManualUpdateRequestValidationException(
                        "New site $newSiteNbr is the asset's current site. Please select a different site.")
                }
            }
            ManualUpdateAction.ADD_AND_MOVE -> {

            }
        }
    }
}