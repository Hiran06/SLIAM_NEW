package com.r3.ncr.api.client.dto

import com.r3.ncr.api.dto.*
import com.r3.ncr.api.model.Asset
import net.corda.core.contracts.StateAndRef
import com.r3.ncr.api.service.import.data.AssetRecord
import com.r3.ncr.cordapp.states.asset.*
import java.util.UUID

fun Asset.toAssetData(assetId: UUID): AssetData =
    AssetData(
        assetId = assetId,
        productId = productId!!,
        serialNbr = serialNbr!!,
        serviceProviderId = null,
        softwareKeyId = softwareKeyId,
        siteId = if(site?.id != null) UUID.fromString(site.id) else null,
        customerId = if(customer?.id != null) UUID.fromString(customer.id) else null,
        atDestination = atDestination,
        retired = isretired,
        services = services.map{it.serviceCategory!!},
        contracts = contracts.map{it.contractNbr}
    )

fun AssetDto.toAssetData(assetId: UUID): AssetData =
    AssetData(
        assetId = assetId,
        productId = productId!!,
        serialNbr = serialNbr!!,
        serviceProviderId = null,
        softwareKeyId = softwareKeyId,
        siteId = if(site?.id != null) UUID.fromString(site.id) else null,
        customerId = if(customer?.id != null) UUID.fromString(customer.id) else null,
        atDestination = atDestination,
        retired = retired,
        services = services.map{it.serviceCategory!!},
        contracts = contracts.map{it.contractNbr!!}
    )

fun AssetState.toAssetDto(): AssetDto =
    AssetDto(
        id = assetId.toString(),
        itemInstance = null,
        manufacturer = null,
        productId = productId,
        serialNbr = serialNbr,
        softwareKeyId = softwareKeyId,
        owner = null,
        retired = retired,
        active = retired,
        status = AssetStatus.PendingApproval,
        atDestination = atDestination,
        site = if(siteId != null) SiteDto(siteId.toString()) else null,
        customer = if(customerId != null) CustomerDto(customerId.toString()) else null,
        services = services.map{ServiceDto(it)},
        contracts = contracts.map{ContractDto(it, null, null)}
    )

fun AssetState.toAssetActivityDto(): AssetActivityDto =
    AssetActivityDto(
        assetId = assetId.toString(),
        softwareKeyId = softwareKeyId,
        retired = retired,
        status = AssetStatus.PendingApproval,
        atDestination = atDestination,
        site = if(siteId != null) SiteDto(siteId.toString()) else null,
        customer = if(customerId != null) CustomerDto(customerId.toString()) else null,
        services = services,
        contracts = contracts,
        actionOwner = actionOwner,
        updatedAt = updatedAt
    )

fun StateAndRef<AssetState>.toAssetDto(): AssetDto = with(state.data) { this.toAssetDto() }

fun StateAndRef<AssetState>.toAssetActivityDto(): AssetActivityDto = with(state.data) { this.toAssetActivityDto() }

fun AssetDto.toAssetUpdateData(): AssetUpdateData =
    AssetUpdateData(
        assetId = UUID.fromString(id),
        serviceProviderId = null,
        customerId = if(customer?.id != null) UUID.fromString(customer.id) else null,
        siteId = null,
        softwareKeyId = softwareKeyId,
        atDestination = atDestination,
        retired = retired,
        services = services?.map{it.serviceCategory!!},
        contracts = contracts?.map{it.contractNbr!!},
        rejectionReason = proposalRejectionReason
    )

fun AssetProposalState.toDto(): AssetDto =
    AssetDto(
        id = assetId.toString(),
        proposalId = linearId.id.toString(),
        itemInstance = null,
        manufacturer = null,
        productId = null,
        serialNbr = null,
        softwareKeyId = softwareKeyId,
        owner = null,
        retired = retired,
        active = retired,
        status = AssetStatus.PendingApproval,
        atDestination = atDestination,
        site = null,
        customer = if(customerId != null) CustomerDto(customerId.toString()) else null,
        services = services.map{ServiceDto(it)},
        contracts = contracts.map{ContractDto(it, null, null)},
        proposalRejectionReason = rejectionReason
    )

fun StateAndRef<AssetProposalState>.toDto(): AssetDto = with(state.data) { toDto() }

