package com.r3.ncr.cordapp.states.asset

import com.r3.ncr.cordapp.contracts.AssetContract
import com.r3.ncr.cordapp.schema.NcrSchemaV1
import net.corda.core.contracts.BelongsToContract
import net.corda.core.contracts.LinearState
import net.corda.core.contracts.UniqueIdentifier
import net.corda.core.identity.AbstractParty
import net.corda.core.schemas.MappedSchema
import net.corda.core.schemas.PersistentState
import net.corda.core.schemas.QueryableState
import net.corda.core.serialization.CordaSerializable
import java.time.LocalDate
import java.util.UUID

@BelongsToContract(AssetContract::class)
data class AssetState(
    val status: AssetStatus,
    val productId: String,
    val serialNbr: String,
    val customerId: String?,
    val assetOwner: String,
    val serviceProviderId: String?,
    val softwareKeyId: String?,
    val locationId: String?,

    val isLocationUpdate: Boolean = false,
    val atDestination: Boolean = false,
    val isRetired: Boolean = false,
    val isContractUpdate: Boolean = false,
    val isServiceUpdate: Boolean = false,
    val isOwnerUpdate: Boolean = false,

    val lastService: LocalDate?,
    val lastUpdate: LocalDate?,
    val serviceIds: Set<String>?,
    val contractIds: Set<String>?,

    val owner: AbstractParty,
    val client: AbstractParty,
    override val linearId: UniqueIdentifier = UniqueIdentifier()
) : LinearState, QueryableState {
    override val participants: List<AbstractParty> = listOf(owner, client)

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
                isLocationUpdate,
                isRetired,
                isContractUpdate,
                isServiceUpdate,
                isOwnerUpdate,
                lastService,
                lastUpdate,
                serviceIds,
                contractIds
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

    val isLocationUpdate: Boolean = false,
    val isGeoCoordinateUpdate: Boolean = false,
    val atDestination: Boolean = false,
    val isRetired: Boolean = false,

    val lastService: LocalDate?,
    val lastUpdate: LocalDate,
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
