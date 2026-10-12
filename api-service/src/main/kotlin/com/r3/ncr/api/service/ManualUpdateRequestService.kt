package com.r3.ncr.api.service

import com.r3.ncr.api.dto.ManualUpdateRequestDto
import com.r3.ncr.api.model.ManualUpdateRequest
import com.r3.ncr.api.model.enum.ManualUpdateAction
import com.r3.ncr.api.model.enum.ManualUpdateStatus
import com.r3.ncr.api.repository.AssetRepository
import com.r3.ncr.api.repository.EntitlementRepository
import com.r3.ncr.api.repository.ManualUpdateRequestRepository
import com.r3.ncr.api.repository.SuggestedEntitlementRepository
import org.slf4j.Logger
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service
import java.time.LocalDate

interface ManualUpdateRequestService {
    fun createManualUpdateRequest(request: ManualUpdateRequestDto): String
}

@Service
class ManualUpdateRequestServiceImpl(
    private val manualUpdateRequestRepository: ManualUpdateRequestRepository,
    private val assetRepository: AssetRepository,
    private val entitlementRepository: EntitlementRepository,
    private val suggestedEntitlementRepository: SuggestedEntitlementRepository
) : ManualUpdateRequestService {

    private val logger: Logger = LoggerFactory.getLogger(this::class.java)

    companion object {
        const val REQUESTER_NOTE_MIN_LENGTH = 5
        const val REQUESTER_NOTE_MAX_LENGTH = 500
    }

    override fun createManualUpdateRequest(request: ManualUpdateRequestDto): String {
        logger.info("Creating manual update request with requester: ${request.requester}")
        
        validateRequest(request)
        val asset = assetRepository.findById(request.assetId!!).orElseThrow {
            IllegalArgumentException("Asset doesn't exist for Asset Id: ${request.assetId}")
        }

        val manualUpdateRequest = ManualUpdateRequest(
            id = request.id,
            asset = asset,
            requesterNote = request.requesterNote?.trim(),
            actionType = ManualUpdateAction.valueOf(request.actionType!!),
            status = ManualUpdateStatus.Submitted,
            newSiteNbr = request.newSiteNbr,
            closeDate = request.closeDate,
            closeNotes = request.closeNotes,
            requester = request.requester,
            requestDate = LocalDate.now()
        )

        val savedEntity = manualUpdateRequestRepository.saveAndFlush(manualUpdateRequest)
        logger.info("Manual update request created with id: ${savedEntity.id}")

        return savedEntity.id!!
    }

    private fun validateRequest(request: ManualUpdateRequestDto) {
        val requesterNote = request.requesterNote?.trim()
        require(!requesterNote.isNullOrEmpty()) { "A requester note is required to submit a manual update request." }
        require(requesterNote.length in REQUESTER_NOTE_MIN_LENGTH..REQUESTER_NOTE_MAX_LENGTH) {
            "Requester note must be between $REQUESTER_NOTE_MIN_LENGTH and $REQUESTER_NOTE_MAX_LENGTH characters."
        }

        val assetId = request.assetId?.trim()
        require(!assetId.isNullOrBlank()) { "An asset ID is required to submit a manual update request." }

        val actionType = requireNotNull(request.actionType) { "An action type is required to submit a manual update request." }
        when (ManualUpdateAction.valueOf(actionType)) {
            ManualUpdateAction.CANCEL -> {
                val entitlementExists = entitlementRepository.findServicesByAssetId(assetId).isNotEmpty()
                val suggestedEntitlementExists = suggestedEntitlementRepository.findSuggestedServicesByAssetId(assetId).isNotEmpty()
                require(!(entitlementExists || suggestedEntitlementExists)) {
                    "Cancel action is available only for assets in Entitled or Review Entitlements status."
                }
            }
            ManualUpdateAction.ADD -> {
                val entitlementExists = entitlementRepository.findServicesByAssetId(assetId).isNotEmpty()
                val suggestedEntitlementExists = suggestedEntitlementRepository.findSuggestedServicesByAssetId(assetId).isNotEmpty()
                require(!(!entitlementExists && !suggestedEntitlementExists)) {
                    "ADD action is allowed only for \"Not Entitled\" assets"                }
            }
            ManualUpdateAction.MOVE -> {

            }
            ManualUpdateAction.ADD_AND_MOVE -> {

            }
        }
    }
}