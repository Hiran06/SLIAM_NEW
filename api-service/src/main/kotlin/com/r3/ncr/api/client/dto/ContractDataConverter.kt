package com.r3.ncr.api.client.dto

import com.r3.ncr.api.dto.AssetDto
import com.r3.ncr.api.dto.ContractDto
import com.r3.ncr.api.dto.CustomerDto
import net.corda.core.contracts.StateAndRef
import com.r3.ncr.api.dto.EntitlementDto
import com.r3.ncr.api.model.Contract
import com.r3.ncr.cordapp.states.contract.*
import java.util.UUID

fun ContractDto.toContractData(contractId: UUID): ContractData =
    ContractData(
        contractId = contractId,
        contractNbr = contractNbr!!,
        customerId = UUID.fromString(customer?.id),
        assets = assets.map{ it.itemInstance!! },
        services = services.map{ it.serviceNbr!! }
    )

fun Contract.toContractData(contractId: UUID): ContractData =
    ContractData(
        contractId = contractId,
        contractNbr = contractNbr,
        customerId = UUID.fromString(customer?.id),
        assets = assets.map{ it.itemInstance!! },
        services = entitlements.map{ it.serviceNbr!! }
    )

fun ContractState.toContractDto(): ContractDto =
    ContractDto(
        id = contractId.toString(),
        contractNbr = contractNbr,
        customer = CustomerDto(id = customerId.toString()),
        services = services.map{ EntitlementDto(serviceNbr = it) },
        assets = assets.map{AssetDto(itemInstance = it)}
    )

fun StateAndRef<ContractState>.toContractDto(): ContractDto = with(state.data) { this.toContractDto() }

fun ContractDto.toContractUpdateData(): ContractUpdateData =
    ContractUpdateData(
        contractId = UUID.fromString(id),
        customerId = UUID.fromString(customer?.id),
        assets = assets.map{ it.itemInstance!! },
        services = services.map{ it.serviceNbr!! }
    )

fun ContractProposalState.toDto(contractStatus: ContractStatus): ContractDto =
    ContractDto(
        id = contractId.toString(),
        proposalId = linearId.id.toString(),
        contractNbr = null,
        contractModifier = null,
        customer = if(customerId != null) CustomerDto(id = customerId.toString()) else null,
        ncrId = null,
        status = contractStatus,
        startDate = null,
        endDate = null,
        createdBy = null,
        updatedBy = null,
        createdAt = null,
        updatedAt = null,
        services = services.map{ EntitlementDto(it) },
        assets = assets.map{AssetDto(itemInstance = it)},
        proposalRejectionReason = rejectionReason
    )

fun StateAndRef<ContractProposalState>.toDto(): ContractDto = with(state.data) { toDto() }
