package com.r3.ncr.api.client.dto

import com.r3.ncr.api.dto.*
import com.r3.ncr.api.model.Contract
import com.r3.ncr.cordapp.states.contract.*
import net.corda.core.contracts.StateAndRef
import java.util.*

fun ContractDto.toContractData(contractId: UUID): ContractData =
    ContractData(
        contractId = contractId,
        contractNbr = contractNbr!!,
        contractModifier = contractModifier!!,
        status = status!!,
        customerId = customer?.customerNbr!!,
        assets = assets.map {
            ContractAssetRecord(
                assetId = it.id!!,
                itemInstanceNbr = it.itemInstance,
                endDate = it.endDate,
                status = it.assetServiceStatus
            )
        },
        services = services.map { it.serviceNbr!! }
    )

fun Contract.toContractData(contractId: UUID): ContractData =
    ContractData(
        contractId = contractId,
        contractNbr = contractNbr!!,
        contractModifier = contractModifier!!,
        status = status!!,
        customerId = customer!!.customerNbr!!,
        assets = assets.map {
            ContractAssetRecord(
                assetId = it.assetId!!,
                itemInstanceNbr = it.itemInstanceNbr,
                endDate = it.endDate,
                status = it.status
            )
        },
        services = entitlements.map { it.serviceNbr!! }
    )

fun ContractState.toContractDto(): ContractDto =
    ContractDto(
        id = contractId.toString(),
        contractNbr = contractNbr,
        contractModifier = contractModifier,
        customer = CustomerDto(customerNbr = customerId),
        services = services.map { EntitlementDto(serviceNbr = it) },
        assets = assets.map {
            AssetDto(
                id = it.assetId,
                itemInstance = it.itemInstanceNbr,
                assetServiceStatus = it.status,
                endDate = it.endDate
            )
        },
        status = status,
        addedServices = addedServices,
        removedServices = removedServices,
        updatedAt = updatedAt,
        autoUpdated = autoUpdated,
        assetUpdated = assetUpdated,
        serviceUpdated = serviceUpdated
    )

fun StateAndRef<ContractState>.toContractDto(): ContractDto = with(state.data) { this.toContractDto() }

fun ContractState.toContractHistoryDto(): ContractHistoryDto =
    ContractHistoryDto(
        contractId = contractId.toString(),
        contractNbr = contractNbr,
        contractModifier = contractModifier,
        status = status,
        customer = CustomerDto(customerNbr = customerId),
        assets = assets,
        services = services,
        addedServices = addedServices,
        removedServices = removedServices,
        actionOwner = actionOwner.name.toString(),
        updatedAt = updatedAt,
        autoUpdated = autoUpdated,
        statusUpdated = statusUpdated,
        serviceUpdated = serviceUpdated,
        assetUpdated = assetUpdated
    )