package com.r3.ncr.cordapp.states.asset

import com.r3.ncr.cordapp.contracts.AssetProposalContract
import net.corda.core.contracts.*
import net.corda.core.identity.Party
import net.corda.core.serialization.CordaSerializable
import java.time.LocalDateTime
import java.util.*

@BelongsToContract(AssetProposalContract::class)
data class AssetProposalState(
    val assetStateRef: StateRef,
    val status: AssetProposalStatus,
    val assetId: String,
    val serviceProviderId: String?,
    val softwareKeyId: String?,
    val customerId: String?,
    val locationId: String?,
    val atDestination: Boolean = false,
    val retired: Boolean = false,
    val lastUpdate: LocalDateTime,
    val services: Set<String>?,
    val contracts: Set<String>?,

    val rejectionReason: String? = null,

    val owner: Party,
    val client: Party,
    val proposer: Party,
    val proposee: Party,
    override val linearId: UniqueIdentifier = UniqueIdentifier()
) : LinearState {
    override val participants: List<Party> = listOf(proposer, proposee)
}

@CordaSerializable
data class UpdateAssetData(
    val assetId: String,
    val serviceProviderId: String?,
    val softwareKeyId: String?,
    val customerId: String?,
    val locationId: String?,
    val atDestination: Boolean = false,
    val retired: Boolean = false,
    /*val contractUpdate: Boolean = false,
    val serviceUpdate: Boolean = false,
    val locationUpdate: Boolean = false,
    val ownerUpdate: Boolean = false,*/

    val services: Set<String>?,
    val contracts: Set<String>?,
    val rejectionReason: String? = null
)

enum class AssetProposalStatus {
    PROPOSED,
    ACCEPTED,
    AUTOACCEPTED,
    REJECTED
}