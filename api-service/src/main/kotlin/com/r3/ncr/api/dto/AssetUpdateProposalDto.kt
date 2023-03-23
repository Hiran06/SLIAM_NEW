package com.r3.ncr.api.dto

import com.fasterxml.jackson.annotation.JsonInclude
import com.r3.ncr.cordapp.states.ServiceCategory
import com.r3.ncr.cordapp.states.asset.AssetProposalAction
import com.r3.ncr.cordapp.states.asset.AssetProposalStatus
import java.time.LocalDateTime
import java.util.*

@JsonInclude(JsonInclude.Include.NON_NULL)
data class AssetUpdateProposalDto (

    val status: AssetProposalStatus,
    val assetId: UUID,
    val serviceProviderId: UUID?,
    val customerId: UUID?,
    val siteId: UUID?,
    val softwareKeyId: String?,
    val atDestination: Boolean? = false,
    val retired: Boolean? = false,
    val deleteRequested: Boolean? = false,
    val createdAt: LocalDateTime,
    val updatedAt: LocalDateTime,
    val services: List<ServiceCategory>? = emptyList(),
    val contracts: List<String>? = emptyList(),

    val rejectionReason: String? = null,
    val actionOwner: String,
    val action: AssetProposalAction

)
