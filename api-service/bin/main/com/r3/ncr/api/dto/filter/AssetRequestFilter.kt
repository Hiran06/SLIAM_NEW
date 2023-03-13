package com.r3.ncr.api.dto.filter

import com.r3.ncr.api.model.enum.AssetStatus
import com.r3.ncr.api.model.enum.AssetType
import java.time.LocalDateTime

data class AssetRequestFilter(
    val searchKeyword: String?,
    val status: AssetStatus?,
    val contractId: String? = null,
    val assetType: AssetType?,
    val itemInstance: String?,
    val manufacturer: String?,
    val productId: String?,
    val serialNbr: String?,
    val softwareKeyId: String?,
    val owner: String?,
    val geotag: String?,
    val retired: Boolean? = null,
    val atDestination: Boolean?,
    val createdBy: String?,
    val createdAtFrom: LocalDateTime?,
    val createdAtTo: LocalDateTime?,
    val updatedAtFrom: LocalDateTime?,
    val updatedAtTo: LocalDateTime?,
    val active: Boolean?,
    val customerId: String?,
    val siteId: String?,

    val contractNbr: String? = null
){
    constructor(status: AssetStatus?, contractId: String?): this(
        null,
        status,
        contractId, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, true, null, null)
}
