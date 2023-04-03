package com.r3.ncr.cordapp.states.contract

import com.r3.ncr.cordapp.contracts.ContractContract
import com.r3.ncr.cordapp.schema.NcrSchemaV1
import com.r3.ncr.cordapp.states.ServiceCategory
import net.corda.core.contracts.BelongsToContract
import net.corda.core.contracts.LinearState
import net.corda.core.contracts.StateRef
import net.corda.core.contracts.UniqueIdentifier
import net.corda.core.identity.Party
import net.corda.core.schemas.MappedSchema
import net.corda.core.schemas.PersistentState
import net.corda.core.schemas.QueryableState
import net.corda.core.serialization.CordaSerializable
import java.time.LocalDateTime
import java.util.UUID

@BelongsToContract(ContractContract::class)
data class ContractProposalState(
    val contractStateRef: StateRef?,
    val status: ContractProposalStatus,
    val contractId: UUID,
    val customerId: UUID?,
    val assets: List<String> = emptyList(),
    val services: List<ServiceCategory> = emptyList(),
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
) : LinearState, QueryableState {

    override val participants: List<Party> = listOf(owner, client)
    override fun generateMappedObject(schema: MappedSchema): PersistentState {
        if (schema is NcrSchemaV1) {
            return NcrSchemaV1.PersistentContractProposal(
                id = linearId.id,
                status = status,
                contractId = contractId,
                customerId = customerId,
                services = services,
                assets = assets,
                action = action,
                actionOwner = actionOwner,
                createdAt = createdAt,
                updatedAt = updatedAt,
                rejectionReason = rejectionReason
            )
        } else
            throw IllegalArgumentException("Unsupported Schema")
    }

    override fun supportedSchemas(): Iterable<MappedSchema> {
        return listOf(NcrSchemaV1)
    }

}


@CordaSerializable
data class ContractUpdateData(
    val contractId: UUID,
    val customerId: UUID?,
    val assets: List<String> = emptyList(),
    val services: List<ServiceCategory> = emptyList()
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

@CordaSerializable
enum class ContractProposalAction {
    ISSUE,
    UPDATE,
    DELETE
}