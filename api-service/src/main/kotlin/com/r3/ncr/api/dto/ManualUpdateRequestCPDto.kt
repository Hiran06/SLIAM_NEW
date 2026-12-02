package com.r3.ncr.api.dto

data class ManualUpdateRequestCPDto(
    val id: String? = null,
    val customerNbr: String? = null,
    val customerName: String? = null,
    val productId: String? = null,
    val serialNbr: String? = null,
    val serviceTag: String? = null,
    val requester: String? = null,
    val requestDate: String? = null,
    val requesterNote: String? = null,
    val actionType: String? = null,
    val currentSiteNbr: String? = null,
    val newSiteNbr: String? = null,
    val status: String? = null,
    val closeDate: String? = null,
    val closeNotes: String? = null,
    val updatedAt: String? = null
)