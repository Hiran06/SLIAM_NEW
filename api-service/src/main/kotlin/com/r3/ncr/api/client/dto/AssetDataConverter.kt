package com.r3.ncr.api.client.dto

import com.r3.ncr.api.dto.*
import com.r3.ncr.api.model.Asset
import com.r3.ncr.api.model.Contract
import com.r3.ncr.api.model.Entitlement
import com.r3.ncr.cordapp.states.asset.*
import net.corda.core.contracts.StateAndRef
import java.util.*

fun Asset.toAssetData(entitlements: List<String> = emptyList(), contracts: List<String> = emptyList()): AssetData =
    AssetData(
        assetId = UUID.fromString(id),
        itemInstanceNbr = itemInstance!!,
        productId = productId!!,
        serialNbr = serialNbr!!,
        serviceProviderId = null,
        softwareKeyId = softwareKeyId,
        siteId = if(site?.id != null) UUID.fromString(site.id) else null,
        customerId = if(customer?.id != null) UUID.fromString(customer.id) else null,
        previousCustomerNbr = previousCustomerNbr,
        previousSiteNbr = previousSiteNbr,
        atDestination = atDestination,
        retired = isretired,
        autoMoved = autoMoved,
        services = entitlements,
        contracts = contracts
    )

fun AssetState.toAssetDto(): AssetDto =
    AssetDto(
        id = assetId.toString(),
        itemInstance = null,
        manufacturer = null,
        productId = productId,
        serialNbr = serialNbr,
        softwareKeyId = softwareKeyId,
        retired = retired,
        active = retired,
        status = AssetStatus.PendingApproval,
        atDestination = atDestination,
        site = if(siteId != null) SiteDto(id = siteId.toString()) else null,
        customer = if(customerId != null) CustomerDto(id = customerId.toString()) else null,
        services = services.map{EntitlementDto(serviceNbr = it)},
        contracts = contracts.map{ContractDto(contractNbr = it)}
    )

fun AssetState.toAssetActivityDto(): AssetActivityDto =
    AssetActivityDto(
        assetId = assetId.toString(),
        softwareKeyId = softwareKeyId,
        retired = retired,
        status = AssetStatus.PendingApproval,
        atDestination = atDestination,
        site = if(siteId != null) SiteDto(id = siteId.toString()) else null,
        customer = if(customerId != null) CustomerDto(id = customerId.toString()) else null,
        services = services,
        contracts = contracts,
        actionOwner = actionOwner,
        updatedAt = updatedAt,
        locationUpdated = locationUpdated,
        contractUpdated = contractUpdated,
        serviceUpdated = serviceUpdated,
        ownerUpdated = ownerUpdated
    )

fun StateAndRef<AssetState>.toAssetDto(): AssetDto = with(state.data) { this.toAssetDto() }

fun StateAndRef<AssetState>.toAssetActivityDto(): AssetActivityDto = with(state.data) { this.toAssetActivityDto() }

fun AssetDto.toAssetUpdateData(assetId: String): AssetUpdateData =
    AssetUpdateData(
        assetId = UUID.fromString(assetId),
        serviceProviderId = null,
        customerId = if(customer?.id != null) UUID.fromString(customer.id) else null,
        siteId = null,
        softwareKeyId = softwareKeyId,
        atDestination = atDestination,
        retired = retired,
        services = services.map{it.serviceNbr!!},
        contracts = contracts.map{it.contractNbr!!},
        rejectionReason = proposalRejectionReason
    )

fun AssetProposalState.toDto(): AssetProposalDto =
    AssetProposalDto(
        proposalId = linearId.id.toString(),
        status = status,
        action = action,
        services = services,
        contracts = contracts,
        actionOwner = actionOwner,
        atDestination = atDestination,
        updatedAt = updatedAt,
        assetId = assetId.toString(),
        createdAt = createdAt,
        retired = retired,
        site = if(siteId != null) SiteDto(id = siteId.toString()) else null,
        customer = if(customerId != null) CustomerDto(id = customerId.toString()) else null,
        softwareKeyId = softwareKeyId,
        serviceProviderId = serviceProviderId.toString(),
        rejectionReason = rejectionReason
    )

fun StateAndRef<AssetProposalState>.toDto(): AssetProposalDto = with(state.data) { toDto() }

