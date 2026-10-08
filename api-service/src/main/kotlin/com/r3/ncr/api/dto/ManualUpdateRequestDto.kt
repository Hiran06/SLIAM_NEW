package com.r3.ncr.api.dto

import com.r3.ncr.api.model.enum.ManualUpdateStatus
import java.time.LocalDate

data class ManualUpdateRequestDto (
    val id: String? = null,
    val itemInstance: String? = null,
    val requesterNote: String? = null,
    val actionType: String? = null,
    val status: ManualUpdateStatus = ManualUpdateStatus.Submitted,
    val newSiteNbr: String? = null,
    val closeDate: LocalDate? = null,
    val closeNotes: String? = null,
    val requester: String? = null,
    val requestDate: LocalDate? = LocalDate.now(),
)