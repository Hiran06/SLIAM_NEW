package com.r3.ncr.cordapp.states

import com.r3.ncr.cordapp.contracts.AssetContract
import com.r3.ncr.cordapp.schema.NcrSchemaV1
import java.util.UUID
import net.corda.core.contracts.BelongsToContract
import net.corda.core.identity.AbstractParty
import net.corda.core.schemas.MappedSchema
import net.corda.core.schemas.PersistentState
import net.corda.core.schemas.QueryableState
import net.corda.core.serialization.CordaSerializable
import java.time.LocalDate
import java.time.LocalDateTime

@BelongsToContract(AssetContract::class)
class AssetState(
    val id: UUID,
    val assetType: AssetType,
    val manufacturer: String,
    val productId: String,
    val serialNbr: String,
    val softwareKeyId: String,

    val owner: AbstractParty,
    val client: AbstractParty,
    val serviceProvider: String,
    //val serviceProvider: AbstractParty,

    val contractId: String?,
    val contractHash: String?,
    val address: String,
    val geoTag: String,
    val atDestination: Boolean,
    val isRetired: Boolean,
    val serviceAt: LocalDate,
    val updatedAt: LocalDateTime,
    val createdAt: LocalDateTime,

    override val participants: List<AbstractParty> = listOf(owner, client)
) : QueryableState {

    override fun generateMappedObject(schema: MappedSchema): PersistentState =
        when (schema) {
            is NcrSchemaV1 -> NcrSchemaV1.PersistentAsset(
                uuid = id,
                assetType = AssetType.ATM.toString(),
                manufacturer = manufacturer,
                productId = productId,
                serialNbr = serialNbr,
                softwareKeyId = softwareKeyId,
                owner = owner.nameOrNull()?.commonName,
                client = client.nameOrNull()?.commonName,
                serviceProvider = serviceProvider,
                contractId = contractId,
                contractHash = contractHash,
                address = address,
                geoTag = geoTag,
                atDestination = atDestination,
                isRetired = isRetired,
                serviceAt = serviceAt,
                updatedAt = updatedAt,
                createdAt = createdAt
            )
            else -> throw IllegalArgumentException("Unsupported Schema")
        }

    override fun supportedSchemas(): Iterable<MappedSchema> = listOf(NcrSchemaV1)
}

@CordaSerializable
enum class AssetType {
    ATM
}