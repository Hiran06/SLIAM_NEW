package com.r3.ncr.api.client.dto

import com.r3.ncr.api.dto.AssetDto
import com.r3.ncr.api.dto.ContractDto
import com.r3.ncr.api.dto.CustomerDto
import com.r3.ncr.api.dto.EntitlementDto
import com.r3.ncr.api.model.Contract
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
