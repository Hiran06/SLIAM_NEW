package com.r3.ncr.cordapp.states.contract

import com.r3.ncr.cordapp.contracts.ContractContract
import net.corda.core.contracts.BelongsToContract
import net.corda.core.contracts.LinearState
import net.corda.core.contracts.UniqueIdentifier
import net.corda.core.identity.AbstractParty
import net.corda.core.schemas.MappedSchema
import net.corda.core.schemas.PersistentState
import net.corda.core.schemas.QueryableState
import net.corda.core.serialization.CordaSerializable
import java.time.LocalDate
import java.time.LocalDateTime
import java.util.UUID

@BelongsToContract(ContractContract::class)
data class ContractState(
    val status: ContractStatus,
    val contractNbr: String,
    val startDate: LocalDate?,
    val endDate: LocalDate?,
    //val contractAttachmentHash: AttachmentHash?,
    val assets: Set<UUID>?,
    val services: Set<String>,
    val lastUpdate: LocalDate,
    val isAssetUpdated: Boolean? = false,
    val isServiceUpdated: Boolean? = false,
    val isContractPeriodUpdated: Boolean? = false,

    val owner: AbstractParty,
    val client: AbstractParty,

    override val linearId: UniqueIdentifier = UniqueIdentifier()
) : LinearState, QueryableState {

    override val participants: List<AbstractParty> = listOf(owner, client)
    override fun generateMappedObject(schema: MappedSchema): PersistentState {
        TODO("Not yet implemented")
    }

    override fun supportedSchemas(): Iterable<MappedSchema> {
        TODO("Not yet implemented")
    }

}


@CordaSerializable
data class ContractData(
    val contractNbr: String,
    val startDate: LocalDate?,
    val endDate: LocalDate?,
    //val contractAttachmentHash: AttachmentHash?,
    val assets: Set<UUID>?,
    val services: Set<String>,
    val updatedAt: LocalDateTime,
    val isAssetUpdated: Boolean?,
    val isServiceUpdated: Boolean?,
    val isContractPeriodUpdated: Boolean
)

@CordaSerializable
enum class ContractStatus {
    INITIALIZED,
    REPROPOSED,
    PROPOSED,
    ACCEPTED,
    REJECTED
}