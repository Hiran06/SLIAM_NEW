package com.r3.ncr.api.service

import com.r3.ncr.api.dto.ManualUpdateRequestDto
import com.r3.ncr.api.model.ManualUpdateRequest
import com.r3.ncr.api.model.enum.ManualUpdateAction
import com.r3.ncr.api.model.enum.ManualUpdateStatus
import com.r3.ncr.api.repository.ManualUpdateRequestRepository
import org.slf4j.Logger
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service
import java.time.LocalDate

interface ManualUpdateRequestService {
    fun createManualUpdateRequest(request: ManualUpdateRequestDto): String
}

@Service
class ManualUpdateRequestServiceImpl(
    private val manualUpdateRequestRepository: ManualUpdateRequestRepository
) : ManualUpdateRequestService {

    private val logger: Logger = LoggerFactory.getLogger(this::class.java)

    override fun createManualUpdateRequest(request: ManualUpdateRequestDto): String {
        logger.info("Creating manual update request with requester: ${request.requester}")
        val assetId = request.assetId?.trim()
        require(!assetId.isNullOrBlank()) { "An asset ID is required to submit a manual update request." }

        val manualUpdateRequest = ManualUpdateRequest(
            id = request.id,
            assetId = assetId,
            requesterNote = request.requesterNote,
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

    }
}