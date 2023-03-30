package com.r3.ncr.api.dto

import com.fasterxml.jackson.annotation.JsonInclude
import com.r3.ncr.cordapp.states.ServiceCategory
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
    val services: List<ServiceCategory>? = emptyList(),
    val contracts: List<String>? = emptyList(),
    val atDestination: Boolean? = null,

    val locationUpdated: Boolean? = null,
    val contractUpdated: Boolean? = null,
    val serviceUpdated: Boolean? = null,
    val ownerUpdated: Boolean? = null,
    val serviceMismatched: Boolean? = null

)