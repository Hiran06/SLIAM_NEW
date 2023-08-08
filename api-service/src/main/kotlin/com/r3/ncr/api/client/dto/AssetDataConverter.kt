package com.r3.ncr.api.client.dto

import com.r3.ncr.api.dto.*
import com.r3.ncr.api.model.Asset
import com.r3.ncr.cordapp.states.asset.*
import net.corda.core.contracts.StateAndRef
import java.util.*

fun Asset.toAssetData(isServiceUpdate: Boolean = true, isContractUpdate: Boolean = true): AssetData =
    AssetData(
        itemInstanceNbr = itemInstance!!,
        productId = productId!!,
        serialNbr = serialNbr!!,
        assetClass = assetClass,
        softwareKeyId = softwareKeyId,
        siteId = site?.ncrSiteId,
        customerId = customer?.customerNbr,
        previousCustomerNbr = previousCustomerNbr,
        previousSiteNbr = previousSiteNbr,
        atDestination = atDestination,
        retired = isretired,
        autoUpdated = autoUpdated,
        autoMoved = autoMoved,
        isServiceUpdate = isServiceUpdate,
        isContractUpdate = isContractUpdate,
        lastScannedTimeStamp = lastScannedTimeStamp,
        locationVerificationStatus = locationVerificationStatus,
        scanLatitude = scanLatitude,
        scanLongitude = scanLongitude,
        services = entitlements.mapNotNull { it.serviceNbr },
        contracts = latestActiveContract?.let { contract ->
            listOf(
                ContractUniqueId(
                    contractNbr = contract.contractNbr!!,
                    contractModifier = contract.contractModifier!!
                )
            )
        } ?: emptyList(),
        evolvedBy = updatedBy
    )

fun AssetState.toAssetDto(): AssetDto =
    AssetDto(
        id = assetId.toString(),
        itemInstance = itemInstanceNbr,
        manufacturer = null,
        productId = productId,
        serialNbr = serialNbr,
        softwareKeyId = softwareKeyId,
        retired = retired,
        active = true,
        status = status,
        assetServiceStatus = assetServiceStatus,
        endDate = endDate,
        atDestination = atDestination,
        site = siteId?.map { SiteDto(ncrSiteId = siteId) }?.firstOrNull(),
        customer = customerId?.map { CustomerDto(customerNbr = customerId) }?.firstOrNull(),
        services = services.map {
            EntitlementDto(
                serviceNbr = it,
                autoUpdate = autoUpdated,
                added = addedServices.contains(it),
                removed = removedServices.contains(it)
            )
        } + removedServices.map {
            EntitlementDto(
                serviceNbr = it,
                autoUpdate = autoUpdated,
                removed = true
            )
        },
        addedServices = addedServices,
        removedServices = removedServices,
        contracts = contracts.map { ContractDto(contractNbr = it.contractNbr, contractModifier = it.contractModifier) },
        autoMoved = autoMoved,
        autoUpdated = autoUpdated,
        assetClass = assetClass,
        previousCustomerNbr = previousCustomerNbr,
        previousSiteNbr = previousSiteNbr,
        locationUpdated = locationUpdated,
        serviceUpdated = serviceUpdated,
        contractUpdated = contractUpdated,
        ownerUpdated = ownerUpdated,
        updatedAt = updatedAt,
        lastScannedTimeStamp = lastScannedTimeStamp,
        locationVerificationStatus = locationVerificationStatus,
        scanLatitude = scanLatitude,
        scanLongitude = scanLongitude,
        updatedBy = evolvedBy
    )

fun AssetState.toAssetHistoryDto(historyStateId: String? = null, siteDto: SiteDto? = null, previousSite: SiteDto? = null): AssetHistoryDto =
    AssetHistoryDto(
        historyStateId = historyStateId,
        assetId = assetId.toString(),
        softwareKeyId = softwareKeyId,
        retired = retired,
        status = status,
        atDestination = atDestination,
        site = siteDto ?: siteId?.let { SiteDto(ncrSiteId = siteId) },
        customer = customerId?.let { CustomerDto(customerNbr = customerId) },
        previousSite = previousSite ?: previousSiteNbr?.let { SiteDto(ncrSiteId = previousSiteNbr) },
        services = services,
        addedServices = addedServices,
        removedServices = removedServices,
        contracts = contracts,
        actionOwner = actionOwner.nameOrNull().toString(),
        updatedAt = updatedAt,
        lastScannedTimeStamp = lastScannedTimeStamp,
        locationVerificationStatus = locationVerificationStatus,
        scanLatitude = scanLatitude,
        scanLongitude = scanLongitude,
        evolvedBy = evolvedBy,
        locationUpdated = locationUpdated,
        contractUpdated = contractUpdated,
        serviceUpdated = serviceUpdated,
        ownerUpdated = ownerUpdated,
        autoUpdated = autoUpdated,
        autoMoved = autoMoved,
        otherUpdated = otherUpdated
    )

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
        rejectionReason = proposalRejectionReason,
        evolvedBy = updatedBy!!
    )

fun AssetProposalState.toDto(): AssetProposalDto =
    AssetProposalDto(
        proposalId = linearId.id.toString(),
        status = status,
        action = action,
        services = services,
        contracts = contracts,
        actionOwner = actionOwner.nameOrNull(),
        atDestination = atDestination,
        updatedAt = updatedAt,
        evolvedBy = evolvedBy,
        assetId = assetId.toString(),
        createdAt = createdAt,
        retired = retired,
        site = siteId?.map { SiteDto(ncrSiteId = siteId) }?.firstOrNull(),
        customer = customerId?.map { CustomerDto(customerNbr = customerId) }?.firstOrNull(),
        softwareKeyId = softwareKeyId,
        serviceProviderId = serviceProviderId.toString(),
        rejectionReason = rejectionReason
    )

fun StateAndRef<AssetProposalState>.toDto(): AssetProposalDto = with(state.data) { toDto() }

