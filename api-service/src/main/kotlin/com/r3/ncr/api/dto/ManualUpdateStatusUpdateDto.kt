package com.r3.ncr.api.dto

import com.r3.ncr.api.model.enum.ManualUpdateStatus

data class ManualUpdateStatusUpdateDto(
    val id: String? = null,
    val status: ManualUpdateStatus? = null,
    val closeNotes: String? = null,
)
