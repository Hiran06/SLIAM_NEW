package com.r3.ncr.api.dto

import com.fasterxml.jackson.annotation.JsonInclude
import com.r3.ncr.cordapp.states.asset.AssetStatus
import java.time.LocalDateTime
import java.util.*

@JsonInclude(JsonInclude.Include.NON_NULL)
data class AssetActivityDto (
    val historyStateId: String? = null,

    val assetId: String? = null,
    val status: AssetStatus,
    val customer: CustomerDto?,
    val site: SiteDto?,
    val serviceProviderId: String? = null,
    val softwareKeyId: String?,
    val actionOwner: String,
    val updatedAt: LocalDateTime?,

    val retired: Boolean = false,
    val services: List<String>? = emptyList(),
    val contracts: List<String>? = emptyList(),
    val atDestination: Boolean = false,

    val autoMoved: Boolean = false,
    val locationUpdated: Boolean = false,
    val contractUpdated: Boolean = false,
    val serviceUpdated: Boolean = false,
    val ownerUpdated: Boolean = false

)