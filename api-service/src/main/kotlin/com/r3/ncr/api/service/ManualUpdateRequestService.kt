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
    fun createManualUpdateRequest(request: ManualUpdateRequestDto, requesterEmail: String?): String
}

class ManualUpdateRequestValidationException(message: String) : IllegalArgumentException(message)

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

    override fun createManualUpdateRequest(request: ManualUpdateRequestDto, requesterEmail: String?): String {
        logger.info("Creating manual update request with requester: ${request.requester}")
        
        validateRequest(request)
        val asset = assetRepository.findById(request.assetId!!).orElseThrow {
            ManualUpdateRequestValidationException("Asset doesn't exist for Asset Id: ${request.assetId}")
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
            requester = requesterEmail,
            requestDate = LocalDate.now()
        )

        val savedEntity = manualUpdateRequestRepository.saveAndFlush(manualUpdateRequest)
        logger.info("Manual update request created with id: ${savedEntity.id}")

        return savedEntity.id!!
    }

    private fun validateRequest(request: ManualUpdateRequestDto) {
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

            }
            ManualUpdateAction.ADD_AND_MOVE -> {

            }
        }
    }
}