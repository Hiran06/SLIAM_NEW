package com.r3.ncr.api.client.dto

import com.r3.ncr.api.dto.*
import com.r3.ncr.api.model.Contract
import com.r3.ncr.cordapp.states.asset.AssetState
import com.r3.ncr.cordapp.states.asset.AssetStatus
import com.r3.ncr.cordapp.states.contract.*
import net.corda.core.contracts.StateAndRef
import java.util.*

fun ContractDto.toContractData(contractId: UUID): ContractData =
    ContractData(
        contractId = contractId,
        contractNbr = contractNbr!!,
        contractModifier = contractModifier!!,
        customerId = customer?.customerNbr!!,
        assets = assets.map{ ContractAssetRecord(assetId = it.id!!, itemInstanceNbr = it.itemInstance, endDate = it.endDate, status = it.assetServiceStatus) },
        services = services.map{ it.serviceNbr!! }
    )

fun Contract.toContractData(contractId: UUID): ContractData =
    ContractData(
        contractId = contractId,
        contractNbr = contractNbr!!,
        contractModifier = contractModifier!!,
        customerId = customer?.customerNbr!!,
        assets = assets.map{ ContractAssetRecord(assetId = it.assetId!!, itemInstanceNbr = it.itemInstanceNbr, endDate = it.endDate, status = it.status) },
        services = entitlements.map{ it.serviceNbr!! }
    )

fun ContractState.toContractDto(): ContractDto =
    ContractDto(
        id = contractId.toString(),
        contractNbr = contractNbr,
        customer = CustomerDto(id = customerId.toString()),
        services = services.map{ EntitlementDto(serviceNbr = it) },
        assets = assets.map{ AssetDto(id = it.assetId, itemInstance = it.itemInstanceNbr, assetServiceStatus = it.status, endDate = it.endDate) }
    )

fun StateAndRef<ContractState>.toContractDto(): ContractDto = with(state.data) { this.toContractDto() }

fun ContractState.toContractHistoryDto(): ContractHistoryDto =
    ContractHistoryDto(
        contractId = contractId.toString(),
        status = status,
        customer = if (customerId != null) CustomerDto(id = customerId.toString()) else null,
        services = services,
        addedServices = addedServices,
        removedServices = removedServices,
        actionOwner = actionOwner.toString(),
        updatedAt = updatedAt,
        serviceUpdated = serviceUpdated,
        assetUpdated = assetUpdated,
        autoUpdated = autoUpdated
    )