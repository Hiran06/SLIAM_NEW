package com.r3.ncr.cordapp.states

import com.r3.ncr.cordapp.contracts.ContractContract
import java.util.UUID
import net.corda.core.contracts.BelongsToContract
import net.corda.core.contracts.LinearState
import net.corda.core.contracts.UniqueIdentifier
import net.corda.core.identity.AbstractParty
import net.corda.core.serialization.CordaSerializable
import java.time.LocalDate
import java.time.LocalDateTime

@BelongsToContract(ContractContract::class)
class ContractState(
    val status: ContractStatus,

    val contractId: String,
    val ncr: AbstractParty,
    val client: AbstractParty,
    val startDate: LocalDate?,
    val endDate: LocalDate?,
    //val contractAttachmentHash: AttachmentHash?,
    //val assets: Set<AssetId>?,
    //val services: Set<Service>,
    val updatedAt: LocalDateTime,
    val isAssetUpdated: Boolean,
    val isContractPeriodUpdated: Boolean,

    override val linearId: UniqueIdentifier = UniqueIdentifier()
) : LinearState {

    override val participants: List<AbstractParty> = listOf(ncr, client)

}

@CordaSerializable
enum class ContractStatus {
    INITIALIZED,
    REPROPOSED,
    PROPOSED,
    ACCEPTED,
    REJECTED
}