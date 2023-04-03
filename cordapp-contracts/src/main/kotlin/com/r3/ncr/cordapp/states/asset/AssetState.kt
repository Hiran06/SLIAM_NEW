package com.r3.ncr.cordapp.states.asset

import com.r3.ncr.cordapp.contracts.AssetContract
import com.r3.ncr.cordapp.schema.NcrSchemaV1
import com.r3.ncr.cordapp.states.ServiceCategory
import net.corda.core.contracts.BelongsToContract
import net.corda.core.contracts.LinearState
import net.corda.core.contracts.UniqueIdentifier
import net.corda.core.identity.Party
import net.corda.core.schemas.MappedSchema
import net.corda.core.schemas.PersistentState
import net.corda.core.schemas.QueryableState
import net.corda.core.serialization.CordaSerializable
import java.time.LocalDateTime
import java.util.UUID

@BelongsToContract(AssetContract::class)
data class AssetState(

    val status: AssetStatus,
    val assetId: UUID,
    val productId: String,
    val serialNbr: String,
    val customerId: UUID?,
    val serviceProviderId: UUID?,
    val siteId: UUID?,
    val softwareKeyId: String?,
    val retired: Boolean = false,
    val services: List<ServiceCategory> = emptyList(),
    val contracts: List<String> = emptyList(),

    val locationUpdated: Boolean = false,
    val atDestination: Boolean = false,
    val contractUpdated: Boolean = false,
    val serviceUpdated: Boolean = false,
    val ownerUpdated: Boolean = false,
    val serviceMismatched: Boolean = false,

    val actionOwner: String,
    val updatedAt: LocalDateTime?,

    val owner: Party,
    val client: Party,
    override val linearId: UniqueIdentifier = UniqueIdentifier()
) : LinearState, QueryableState {
    override val participants: List<Party> = listOf(owner, client)

    override fun generateMappedObject(schema: MappedSchema): PersistentState {
        if (schema is NcrSchemaV1) {
            return NcrSchemaV1.PersistentAsset(
                assetId,
                status,
                productId,
                serialNbr,
                serviceProviderId,
                customerId,
                softwareKeyId,
                siteId,
                atDestination,
                retired,
                locationUpdated,
                contractUpdated,
                serviceUpdated,
                ownerUpdated,
                serviceMismatched,
                actionOwner,
                updatedAt,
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
    val serviceProviderId: UUID?,
    val siteId: UUID?,
    val customerId: UUID?,
    val softwareKeyId: String?,
    val atDestination: Boolean? = false,
    val retired: Boolean? = false,
    val services: List<ServiceCategory> = emptyList(),
    val contracts: List<String> = emptyList()
  )

@CordaSerializable
enum class AssetStatus {
    PendingApproval,
    Initialized,
    Updated,
    Retired
}

@CordaSerializable
data class AssetIssueResult(
    val assetId: UUID,
    val proposalId: UUID
) {
    override fun toString(): String {
        return "AssetIssueResult(assetId=$assetId, proposalId=$proposalId)"
    }
}