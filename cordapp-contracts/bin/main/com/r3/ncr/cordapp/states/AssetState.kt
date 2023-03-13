/*
package com.r3.ncr.cordapp.states

import com.r3.ncr.cordapp.contracts.AssetContract
import com.r3.ncr.cordapp.schema.NcrSchemaV1
import java.util.UUID
import net.corda.core.contracts.BelongsToContract
import net.corda.core.contracts.LinearState
import net.corda.core.contracts.UniqueIdentifier
import net.corda.core.identity.AbstractParty
import net.corda.core.schemas.MappedSchema
import net.corda.core.schemas.PersistentState
import net.corda.core.schemas.QueryableState
import net.corda.core.serialization.CordaSerializable
import java.math.BigDecimal
import java.time.LocalDate
import java.time.LocalDateTime

@BelongsToContract(AssetContract::class)
class AssetState(

    val assetStatus: AssetStatus,
    val productId: String,
    val serialNbr: String,
    val serviceProviderId: String,
    val softwareKeyId: String,
    val contractId: String?,
    val locationId: String?,
    val isAddressUpdate: Boolean,
    val isGeoCoordinateUpdate: Boolean,
    val atDestination: Boolean,
    val isRetired: Boolean,
    val lastService: LocalDate,
    val lastUpdate: LocalDateTime,
    val services: Set<String>?,
    val owner: AbstractParty,
    val client: AbstractParty,

    override val linearId: UniqueIdentifier = UniqueIdentifier()
) : QueryableState, LinearState {

    override val participants: List<AbstractParty> = listOf(owner, client)

    override fun generateMappedObject(schema: MappedSchema): PersistentState =
        when (schema) {
            is NcrSchemaV1 -> NcrSchemaV1.PersistentAsset(
                productId = productId,
                serialNbr = serialNbr,
                softwareKeyId = softwareKeyId,
                owner = owner.nameOrNull()?.commonName,
                client = client.nameOrNull()?.commonName,
                serviceProviderId = serviceProviderId,
                contractId = contractId,
                atDestination = atDestination,
                isRetired = isRetired,
                updatedAt = updatedAt
            )
            else -> throw IllegalArgumentException("Unsupported Schema")
        }

    override fun supportedSchemas(): Iterable<MappedSchema> = listOf(NcrSchemaV1)
}

@CordaSerializable
data class AssetData(
    val softwareKeyId: String,
    val owner: AbstractParty,
    val client: AbstractParty,
    val serviceProviderId: String,

    val contractId: String?,
    val siteId: String,
    val atDestination: Boolean,
    val isRetired: Boolean,
    val serviceAt: LocalDate
)

//fun AssetData.toAssetState() = AssetState()

@CordaSerializable
enum class AssetStatus {
    INITIALIZED,
    PROPOSED,
    ACCEPTED,
    REJECTED
}*/
