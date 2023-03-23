package com.r3.ncr.cordapp.states.contract

import com.r3.ncr.cordapp.contracts.ContractProposalContract
import com.r3.ncr.cordapp.states.ServiceCategory
import net.corda.core.contracts.BelongsToContract
import net.corda.core.contracts.LinearState
import net.corda.core.contracts.StateRef
import net.corda.core.contracts.UniqueIdentifier
import net.corda.core.identity.Party
import net.corda.core.serialization.CordaSerializable
import java.time.LocalDateTime
import java.util.UUID

@BelongsToContract(ContractProposalContract::class)
data class ContractProposalState(
    val contractStateRef: StateRef?,
    val status: ContractProposalStatus,
    val contractId: UUID,
    val customerId: UUID?,
    val assets: List<String>? = emptyList(),
    val services: List<ServiceCategory>? = emptyList(),
    val createdAt: LocalDateTime,
    val updatedAt: LocalDateTime,

    val rejectionReason: String? = null,
    val actionOwner: String,
    val action: ContractProposalAction,

    val owner: Party,
    val client: Party,
    val proposer: Party,
    val proposee: Party,

    override val linearId: UniqueIdentifier = UniqueIdentifier()
) : LinearState {

    override val participants: List<Party> = listOf(owner, client)

}


@CordaSerializable
data class ContractUpdateData(
    val contractId: UUID,
    val customerId: UUID?,
    val assets: List<String>?,
    val services: List<ServiceCategory>?
)

@CordaSerializable
enum class ContractProposalStatus {
    PendingApproval,
    Initialized,
    Proposed,
    Accepted,
    AutoAccepted,
    Rejected,
    Deleted
}

enum class ContractProposalAction {
    ADD,
    UPDATE,
    DELETE
}