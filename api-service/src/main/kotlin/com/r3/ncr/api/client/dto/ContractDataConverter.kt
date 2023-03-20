package com.r3.ncr.api.client.dto

import com.r3.ncr.api.dto.AssetDto
import com.r3.ncr.api.dto.ContractDto
import com.r3.ncr.api.dto.CustomerDto
import net.corda.core.contracts.StateAndRef
import com.r3.ncr.api.dto.ServiceDto
import com.r3.ncr.api.model.enum.ServiceCategory
import com.r3.ncr.cordapp.states.contract.*
import java.util.UUID

fun ContractDto.toContractData(): ContractData =
    ContractData(
        contractNbr = contractNbr!!,
        customerId = UUID.fromString(customer?.id),
        assets = assets?.map{ it.serialNbr!! },
        services = services?.map{ it.serviceCategory.toString() },
        assetUpdated = false,
        serviceUpdated = false
    )

fun ContractState.toContractDto(contractStatus: ContractStatus? = null): ContractDto =
    ContractDto(
        id = linearId.id.toString(),
        contractNbr = contractNbr,
        customerId = customerId.toString(),
        services = services?.map{ ServiceDto(ServiceCategory.valueOf(it)) },
        assets = assets?.map{AssetDto(null, it)}
    )

fun StateAndRef<ContractState>.toContractDto(): ContractDto = with(state.data) { this.toContractDto() }

fun ContractDto.toContractUpdateData(): ContractUpdateData =
    ContractUpdateData(
        contractId = UUID.fromString(id),
        customerId = UUID.fromString(customer?.id),
        assets = assets?.map{ it.serialNbr!! },
        services = services?.map{ it.serviceCategory.toString() }
    )

fun ContractProposalState.toDto(contractStatus: ContractStatus? = null): ContractDto =
    ContractDto(
        id = contractId.toString(),
        proposalId = linearId.id.toString(),
        contractNbr = null,
        customer = if(customerId != null) CustomerDto(customerId.toString()) else null,
        ncrId = null,
        status = null,
        startDate = null,
        endDate = null,
        createdBy = null,
        updatedBy = null,
        createdAt = null,
        updatedAt = null,
        services = services?.map{ ServiceDto(ServiceCategory.valueOf(it)) },
        assets = assets?.map{AssetDto(null, it)},
        proposalRejectionReason = rejectionReason
    )

fun StateAndRef<ContractProposalState>.toDto(): ContractDto = with(state.data) { toDto() }
