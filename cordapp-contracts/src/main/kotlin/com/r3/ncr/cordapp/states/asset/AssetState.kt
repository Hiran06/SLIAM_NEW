package com.r3.ncr.cordapp.states.asset

import com.r3.ncr.cordapp.contracts.AssetContract
import com.r3.ncr.cordapp.schema.NcrSchemaV1
import com.r3.ncr.cordapp.states.ActionOwner
import net.corda.core.contracts.BelongsToContract
import net.corda.core.contracts.LinearState
import net.corda.core.contracts.UniqueIdentifier
import net.corda.core.identity.Party
import net.corda.core.schemas.MappedSchema
import net.corda.core.schemas.PersistentState
import net.corda.core.schemas.QueryableState
import net.corda.core.serialization.CordaSerializable
import java.time.LocalDateTime

@BelongsToContract(AssetContract::class)
data class AssetState(
    //TODO:: To Keep ref of Proposal Accepted State ref
    val status: AssetStatus,
    val productId: String,
    val serialNbr: String,
    val customerId: String?,
    val assetOwner: String,
    val serviceProviderId: String?,
    val softwareKeyId: String?,
    val locationId: String?,

    val locationUpdated: Boolean = false,
    val atDestination: Boolean = false,
    val retired: Boolean = false,
    val contractUpdated: Boolean = false,
    val serviceUpdated: Boolean = false,
    val ownerUpdated: Boolean = false,
    val serviceMismatched: Boolean = false,

    val actionOwner: ActionOwner,
    val lastUpdate: LocalDateTime?,
    val services: Set<String>?,
    val contracts: Set<String>?,

    val owner: Party,
    val client: Party,
    override val linearId: UniqueIdentifier = UniqueIdentifier()
) : LinearState, QueryableState {
    override val participants: List<Party> = listOf(owner, client)

    override fun generateMappedObject(schema: MappedSchema): PersistentState {
        if (schema is NcrSchemaV1) {
            return NcrSchemaV1.PersistentAsset(
                linearId.id,
                status,
                productId,
                serialNbr,
                assetOwner,
                serviceProviderId,
                customerId,
                softwareKeyId,
                locationId,
                atDestination,
                locationUpdated,
                retired,
                contractUpdated,
                serviceUpdated,
                ownerUpdated,
                serviceMismatched,
                actionOwner,
                lastUpdate,
                services,
                contracts
            )
        } else
            throw IllegalArgumentException("Unsupported Schema")
    }

    override fun supportedSchemas(): Iterable<MappedSchema> {
        return listOf(NcrSchemaV1)
    }
}

@CordaSerializable
data class AssetData(
    val productId: String,
    val serialNbr: String,
    val serviceProviderId: String?,
    val owner: String,
    val softwareKeyId: String?,
    val locationId: String?,
    val customerId: String?,

    val locationUpdate: Boolean = false,
    val atDestination: Boolean = false,
    val retired: Boolean = false,
    val contractUpdated: Boolean = false,
    val serviceUpdated: Boolean = false,
    val ownerUpdated: Boolean = false,
    val serviceMismatched: Boolean = false,

    val lastService: LocalDateTime?,
    val lastUpdate: LocalDateTime,
    val services: Set<String>?,
    val contracts: Set<String>?
  )

@CordaSerializable
enum class AssetStatus {
    INITIALIZED,
    UPDATED,
    RETIRED,
    DELETED
}
