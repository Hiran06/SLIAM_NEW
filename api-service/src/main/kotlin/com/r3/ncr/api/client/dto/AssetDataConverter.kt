package com.r3.ncr.api.client.dto

import com.r3.ncr.api.dto.*
import com.r3.ncr.api.model.Asset
import com.r3.ncr.cordapp.states.asset.*
import net.corda.core.contracts.StateAndRef
import java.util.*

fun Asset.toAssetData(): AssetData =
    AssetData(
        assetId = UUID.fromString(id),
        itemInstanceNbr = itemInstance!!,
        productId = productId!!,
        serialNbr = serialNbr!!,
        assetClass = assetClass,
        serviceProviderId = null,
        softwareKeyId = softwareKeyId,
        siteId = site?.ncrSiteId,
        customerId = customer?.customerNbr,
        previousCustomerNbr = previousCustomerNbr,
        previousSiteNbr = previousSiteNbr,
        atDestination = atDestination,
        retired = isretired,
        autoMoved = autoMoved,
        services = entitlements.mapNotNull { it.serviceNbr },
        contracts = latestActiveContract?.let {
            listOf(
                ContractUniqueId(
                    contractNbr = latestActiveContract.contractNbr!!,
                    contractModifier = latestActiveContract.contractModifier!!
                )
            )
        } ?: emptyList()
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
        site = if (siteId != null) SiteDto(id = siteId.toString()) else null,
        customer = if (customerId != null) CustomerDto(id = customerId.toString()) else null,
        services = services.map { EntitlementDto(serviceNbr = it) },
        contracts = contracts.map { ContractDto(contractNbr = it.contractNbr, contractModifier = it.contractModifier) }
    )

fun AssetState.toAssetHistoryDto(): AssetHistoryDto =
    AssetHistoryDto(
        assetId = assetId.toString(),
        softwareKeyId = softwareKeyId,
        retired = retired,
        status = status,
        atDestination = atDestination,
        site = if (siteId != null) SiteDto(id = siteId.toString()) else null,
        customer = if (customerId != null) CustomerDto(id = customerId.toString()) else null,
        services = services,
        addedServices = addedServices,
        removedServices = removedServices,
        contracts = contracts,
        actionOwner = actionOwner.toString(),
        updatedAt = updatedAt,
        locationUpdated = locationUpdated,
        contractUpdated = contractUpdated,
        serviceUpdated = serviceUpdated,
        ownerUpdated = ownerUpdated,
        autoUpdated = autoUpdated,
        autoMoved = autoMoved
    )

fun StateAndRef<AssetState>.toAssetDto(): AssetDto = with(state.data) { this.toAssetDto() }

fun StateAndRef<AssetState>.toAssetHistoryDto(): AssetHistoryDto = with(state.data) { this.toAssetHistoryDto() }

fun AssetDto.toAssetUpdateData(assetId: String): AssetUpdateData =
    AssetUpdateData(
        assetId = UUID.fromString(assetId),
        serviceProviderId = null,
        customerId = customer?.customerNbr,
        siteId = site?.ncrSiteId,
        softwareKeyId = softwareKeyId,
        atDestination = atDestination,
        retired = retired,
        services = services.map { it.serviceNbr!! },
        contracts = contracts.map { ContractUniqueId(it.contractNbr!!, it.contractModifier!!) },
        rejectionReason = proposalRejectionReason
    )

fun AssetProposalState.toDto(): AssetProposalDto =
    AssetProposalDto(
        proposalId = linearId.id.toString(),
        status = status,
        action = action,
        services = services,
        contracts = contracts,
        actionOwner = actionOwner.toString(),
        atDestination = atDestination,
        updatedAt = updatedAt,
        assetId = assetId.toString(),
        createdAt = createdAt,
        retired = retired,
        site = if (siteId != null) SiteDto(id = siteId.toString()) else null,
        customer = if (customerId != null) CustomerDto(id = customerId.toString()) else null,
        softwareKeyId = softwareKeyId,
        serviceProviderId = serviceProviderId.toString(),
        rejectionReason = rejectionReason
    )

fun StateAndRef<AssetProposalState>.toDto(): AssetProposalDto = with(state.data) { toDto() }

