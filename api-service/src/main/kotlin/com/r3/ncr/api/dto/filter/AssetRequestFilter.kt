package com.r3.ncr.api.dto.filter

import com.r3.ncr.api.model.enum.AssetType
import com.r3.ncr.cordapp.states.asset.AssetStatus
import java.time.LocalDateTime

data class AssetRequestFilter(
    val searchKeyword: String?,
    val status: AssetStatus?,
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
    val customerId: String?,
    val siteId: String?,
    val contractId: String? = null,
    val contractNbr: String? = null,

    val createdBy: String?,
    val createdAtFrom: LocalDateTime?,
    val createdAtTo: LocalDateTime?,
    val updatedAtFrom: LocalDateTime?,
    val updatedAtTo: LocalDateTime?,
    val active: Boolean?,

    val sort: List<String>?

){
    constructor(status: AssetStatus?, contractId: String?, customerId: String?): this(
        null,
        status,
        null,
        null,
        null,
        null,
        null,
        null,
        null,
        null,
        null,
        null,
        customerId,
        null,
        contractId,
        null,
        null,
        null,
        null,
        null,
        null,
        null,
        null)
}
