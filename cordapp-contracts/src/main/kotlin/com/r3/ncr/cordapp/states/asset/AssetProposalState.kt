package com.r3.ncr.cordapp.states.asset

import com.r3.ncr.cordapp.contracts.AssetProposalContract
import com.r3.ncr.cordapp.schema.NcrSchemaV1
import net.corda.core.contracts.*
import net.corda.core.identity.Party
import net.corda.core.schemas.MappedSchema
import net.corda.core.schemas.PersistentState
import net.corda.core.schemas.QueryableState
import net.corda.core.serialization.CordaSerializable
import java.time.LocalDateTime
import java.util.*

@BelongsToContract(AssetProposalContract::class)
data class AssetProposalState(
    val assetStateRef: StateRef?,
    val status: AssetProposalStatus,
    val assetId: UUID,
    val serviceProviderId: UUID? = null,
    val customerId: String? = null,
    val siteId: String? = null,
    val softwareKeyId: String?,
    val atDestination: Boolean = false,
    val retired: Boolean = false,
    val createdAt: LocalDateTime,
    val updatedAt: LocalDateTime,
    val evolvedBy: String? = null,
    val services: List<String> = emptyList(),
    val contracts: List<ContractUniqueId> = emptyList(),
    val serviceReversalStateRef: StateRef? = null,

    val rejectionReason: String? = null,
    val actionOwner: Party,
    val action: AssetProposalAction,

    val proposer: Party,
    val proposee: Party,
    override val linearId: UniqueIdentifier = UniqueIdentifier()
) : LinearState, QueryableState {
    override val participants: List<Party> = listOf(proposer, proposee)
    override fun generateMappedObject(schema: MappedSchema): PersistentState {
        if (schema is NcrSchemaV1) {
            return NcrSchemaV1.PersistentAssetProposal(
                id = linearId.id,
                status = status,
                assetId = assetId,
                serviceProviderId = serviceProviderId,
                customerId = customerId,
                softwareKeyId = softwareKeyId,
                siteId = siteId,
                atDestination = atDestination,
                retired = retired,
                actionOwner = actionOwner,
                rejectionReason = rejectionReason,
                createdAt = createdAt,
                updatedAt = updatedAt,
                action = action,
                contracts = contracts
            )
        } else
            throw IllegalArgumentException("Unsupported Schema")
    }

    override fun supportedSchemas(): Iterable<MappedSchema> {
        return listOf(NcrSchemaV1)
    }
}

@CordaSerializable
data class AssetUpdateData(
    val assetId: UUID,
    val serviceProviderId: UUID? = null,
    val customerId: String? = null,
    val siteId: String? = null,

    val softwareKeyId: String? = null,
    val atDestination: Boolean = false,
    val retired: Boolean = false,
    val services: List<String> = emptyList(),
    val contracts: List<ContractUniqueId> = emptyList(),

    val rejectionReason: String? = null,

    val assetStatus: AssetStatus? = null,
    val proposalAction: AssetProposalAction? = null,
    val evolvedBy: String
)

@CordaSerializable
data class AssetProposalResponse(
    val proposalAction: AssetProposalAction,
    val updatedAsset: AssetState
)

@CordaSerializable
enum class AssetProposalStatus {
    Proposed,
    Accepted,
    Rejected
}

@CordaSerializable
enum class AssetProposalAction {
    ISSUE,
    UPDATE,
    RETIRE
}