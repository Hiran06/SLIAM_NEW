package com.r3.ncr.cordapp.states.asset

import com.r3.ncr.cordapp.contracts.AssetProposalContract
import com.r3.ncr.cordapp.states.ServiceCategory
import net.corda.core.contracts.*
import net.corda.core.identity.Party
import net.corda.core.serialization.CordaSerializable
import java.time.LocalDateTime
import java.util.*

@BelongsToContract(AssetProposalContract::class)
data class AssetProposalState(
    val assetStateRef: StateRef?,
    val status: AssetProposalStatus,
    val assetId: UUID,
    val serviceProviderId: UUID?,
    val customerId: UUID?,
    val siteId: UUID?,
    val softwareKeyId: String?,
    val atDestination: Boolean? = false,
    val retired: Boolean? = false,
    val createdAt: LocalDateTime,
    val updatedAt: LocalDateTime,
    val services: List<ServiceCategory> = emptyList(),
    val contracts: List<String> = emptyList(),

    val rejectionReason: String? = null,
    val actionOwner: String,
    val action: AssetProposalAction,

    val owner: Party,
    val client: Party,
    val proposer: Party,
    val proposee: Party,
    override val linearId: UniqueIdentifier = UniqueIdentifier()
) : LinearState {
    override val participants: List<Party> = listOf(proposer, proposee)
}

@CordaSerializable
data class AssetUpdateData(
    val assetId: UUID,
    val serviceProviderId: UUID?,
    val customerId: UUID?,
    val siteId: UUID?,

    val softwareKeyId: String?,
    val atDestination: Boolean? = false,
    val retired: Boolean? = false,
    val services: List<ServiceCategory> = emptyList(),
    val contracts: List<String> = emptyList(),

    val rejectionReason: String? = null
)

enum class AssetProposalStatus {
    Proposed,
    Initialized,
    AutoAccepted,
    Accepted,
    Rejected,
    Deleted,
    Retired
}

enum class AssetProposalAction {
    ISSUE,
    UPDATE,
    RETIRE
}