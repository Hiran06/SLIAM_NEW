package com.r3.ncr.cordapp.states.contract

import com.r3.ncr.cordapp.contracts.ContractContract
import com.r3.ncr.cordapp.states.ActionOwner
import net.corda.core.contracts.BelongsToContract
import net.corda.core.contracts.LinearState
import net.corda.core.contracts.StateRef
import net.corda.core.contracts.UniqueIdentifier
import net.corda.core.identity.Party
import net.corda.core.serialization.CordaSerializable
import java.time.LocalDateTime
import java.util.UUID

@BelongsToContract(ContractContract::class)
data class ContractProposalState(
    val contractStateRef: StateRef,
    val status: ContractProposalStatus,
    val contractId: String,
    //val contractAttachmentHash: String?,
    val assets: Set<String>?,
    val services: Set<String>,
    val lastUpdate: LocalDateTime,

    val rejectionReason: String? = null,

    val owner: Party,
    val client: Party,
    val proposer: Party,
    val proposee: Party,

    override val linearId: UniqueIdentifier = UniqueIdentifier()
) : LinearState {

    override val participants: List<Party> = listOf(owner, client)

}


@CordaSerializable
data class UpdateContractData(
    val contractId: String,
    //val contractNbr: String,
    //val contractAttachmentHash: AttachmentHash?,
    val assets: Set<String>?,
    val services: Set<String>,
    val updatedAt: LocalDateTime
)

@CordaSerializable
enum class ContractProposalStatus {
    PROPOSED,
    ACCEPTED,
    AUTOACCEPTED,
    REJECTED
}