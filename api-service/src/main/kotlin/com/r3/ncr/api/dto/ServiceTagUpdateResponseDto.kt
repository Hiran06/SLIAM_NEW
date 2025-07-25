package com.r3.ncr.api.dto

import com.fasterxml.jackson.annotation.JsonInclude
import com.fasterxml.jackson.annotation.JsonInclude.Include
import com.r3.ncr.api.model.ServiceTagUpdates
import com.r3.ncr.api.model.ServiceTagUpdates.ServiceTagUpdateStatus
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

@JsonInclude(Include.NON_NULL)
data class ServiceTagUpdateResponseDto(
    val id: String,
    val customerNbr: String? = null,
    val customerName: String? = null,
    val productId: String? = null,
    val serialNbr: String? = null,
    val oldServiceTag: String? = null,
    val newServiceTag: String? = null,
    val updateRequestTimestamp: String? = null,
    val updateRequestedBy: String? = null,
    val updateCompleteTimestamp: String? = null,
    val status: ServiceTagUpdateStatus,
    val recentlyUpdated: Boolean? = false,
    val note: String? = null
)

fun ServiceTagUpdates.toServiceTagUpdateDto() = ServiceTagUpdateResponseDto(
    id = id,
    customerNbr = asset?.customer?.customerNbr ?: "",
    customerName = asset?.customer?.customerName ?: "",
    productId = asset?.productId ?: "",
    serialNbr = asset?.serialNbr ?: "",
    oldServiceTag = oldServiceTag,
    newServiceTag = newServiceTag,
    updateRequestTimestamp = updateRequestTimestamp.format(DateTimeFormatter.ofPattern("dd/MM/yyyy")),
    updateRequestedBy = updateRequestedBy,
    updateCompleteTimestamp = updateCompleteTimestamp?.format(DateTimeFormatter.ofPattern("dd/MM/yyyy")) ?: "",
    status = status,
    recentlyUpdated = if(updateRequestTimestamp.isAfter(LocalDateTime.now().minusDays(14)) || updateCompleteTimestamp?.isAfter(LocalDateTime.now().minusDays(14)) == true) true else false,
    note = note ?: ""
)