package com.r3.ncr.api.dto

import com.fasterxml.jackson.annotation.JsonInclude
import com.r3.ncr.cordapp.states.asset.AssetProposalAction
import com.r3.ncr.cordapp.states.asset.AssetProposalStatus
import com.r3.ncr.cordapp.states.asset.ContractUniqueId
import net.corda.core.identity.CordaX500Name
import java.time.LocalDateTime
import java.util.*

@JsonInclude(JsonInclude.Include.NON_NULL)
data class AssetProposalDto (
    val proposalId: String,
    val status: AssetProposalStatus,
    val assetId: String,
    val customer: CustomerDto?,
    val site: SiteDto?,
    val softwareKeyId: String?,
    val actionOwner: CordaX500Name,
    val action: AssetProposalAction,
    val createdAt: LocalDateTime,
    val serviceProviderId: String? = null,
    val atDestination: Boolean = false,
    val retired: Boolean = false,
    val updatedAt: LocalDateTime = LocalDateTime.now(),
    val evolvedBy: String? = null,
    val services: List<String> = emptyList(),
    val contracts: List<ContractUniqueId> = emptyList(),
    val rejectionReason: String? = null,
    val activityHistory: MutableList<AssetProposalActivityDto> = mutableListOf()

  )

data class AssetProposalActivityDto (

    val status: AssetProposalStatus,
    val actionOwner: CordaX500Name,
    val action: AssetProposalAction,
    val createdAt: LocalDateTime,
    val rejectionReason: String? = null

)

fun AssetProposalDto.toAssetProposalActivity() : AssetProposalActivityDto{
    return AssetProposalActivityDto(
        status = status,
        actionOwner = actionOwner,
        action = action,
        createdAt = createdAt,
        rejectionReason = rejectionReason
    )
}