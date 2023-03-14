package com.r3.ncr.cordapp.states.asset

import com.r3.ncr.cordapp.contracts.AssetProposalContract
import net.corda.core.contracts.BelongsToContract
import net.corda.core.contracts.LinearState
import net.corda.core.contracts.UniqueIdentifier
import net.corda.core.identity.AbstractParty
import net.corda.core.serialization.CordaSerializable
import java.time.LocalDate
import java.util.*

@BelongsToContract(AssetProposalContract::class)
data class AssetProposalState(
    val assetStatus: AssetProposalStatus,
    val id: String,
    val serviceProviderId: String?,
    val softwareKeyId: String?,
    val clientId: String?,
    val locationId: String?,
    val geoTag: String?,

    val atDestination: Boolean = false,
    val isRetired: Boolean = false,
    val isLocationUpdate: Boolean = false,
    val isGeoCoordinateUpdate: Boolean = false,
    val lastService: LocalDate?,
    val lastUpdate: LocalDate,
    val services: Set<String>?,
    val contracts: Set<UUID>?,

    val rejectionReason: String? = null,

    val owner: AbstractParty,
    val client: AbstractParty,
    val proposer: AbstractParty,
    val proposee: AbstractParty,
    override val linearId: UniqueIdentifier = UniqueIdentifier()
) : LinearState {
    override val participants: List<AbstractParty> = listOf(proposer, proposee)
}

@CordaSerializable
data class UpdateAssetData(
    val id: String,
    val serviceProviderId: String?,
    val softwareKeyId: String?,
    val clientId: String?,
    val contractId: String?,
    val locationId: String?,
    val geoTag: String?,

    val isLocationUpdate: Boolean = false,
    val isGeoCoordinateUpdate: Boolean = false,
    val atDestination: Boolean = false,
    val isRetired: Boolean = false,
    val isContractUpdate: Boolean = false,
    val isServiceUpdate: Boolean = false,

    val lastService: LocalDate,
    val lastUpdate: LocalDate,
    val services: Set<String>?,
    val contracts: Set<UUID>?,
    val rejectionReason: String? = null
)

enum class AssetProposalStatus {
    PROPOSED,
    REPROPOSED,
    ACCEPTED,
    REJECTED
}