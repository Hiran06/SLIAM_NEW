package com.r3.ncr.cordapp.states.asset

import com.r3.ncr.cordapp.contracts.AssetContract
import com.r3.ncr.cordapp.schema.NcrSchemaV1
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
    val itemInstanceNbr: String,
    val productId: String,
    val serialNbr: String,
    val previousCustomerNbr: String? = null,
    val previousSiteNbr: String? = null,
    val customerId: UUID?,
    val serviceProviderId: UUID?,
    val siteId: UUID?,
    val softwareKeyId: String?,
    val retired: Boolean = false,
    val autoMoved: Boolean = false,
    val atDestination: Boolean = false,
    val services: List<String> = emptyList(),
    val contracts: List<String> = emptyList(),

    val locationUpdated: Boolean = false,
    val contractUpdated: Boolean = false,
    val serviceUpdated: Boolean = false,
    val ownerUpdated: Boolean = false,

    val actionOwner: String,
    val updatedAt: LocalDateTime?,

    val ncr: Party,
    val client: Party,
    override val linearId: UniqueIdentifier = UniqueIdentifier()
) : LinearState, QueryableState {
    override val participants: List<Party> = listOf(ncr, client)

    override fun generateMappedObject(schema: MappedSchema): PersistentState {
        if (schema is NcrSchemaV1) {
            return NcrSchemaV1.PersistentAsset(
                id = assetId,
                status = status,
                itemInstanceNbr = itemInstanceNbr,
                productId = productId,
                serialNbr = serialNbr,
                serviceProviderId = serviceProviderId,
                customerId = customerId,
                softwareKeyId = softwareKeyId,
                siteId = siteId,
                previousCustomerNbr = previousCustomerNbr,
                previousSiteNbr = previousSiteNbr,
                atDestination = atDestination,
                retired = retired,
                autoMoved = autoMoved,
                locationUpdated = locationUpdated,
                contractUpdated = contractUpdated,
                serviceUpdated = serviceUpdated,
                ownerUpdated = ownerUpdated,
                actionOwner = actionOwner,
                updatedAt = updatedAt,
                services = services,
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
data class AssetData(
    val assetId: UUID,
    val itemInstanceNbr: String,
    val productId: String,
    val serialNbr: String,
    val serviceProviderId: UUID?,
    val siteId: UUID?,
    val customerId: UUID?,
    val previousCustomerNbr: String? = null,
    val previousSiteNbr: String? = null,
    val softwareKeyId: String?,
    val atDestination: Boolean = false,
    val retired: Boolean = false,
    val autoMoved: Boolean = false,
    val services: List<String> = emptyList(),
    val contracts: List<String> = emptyList()
  )

@CordaSerializable
enum class AssetStatus {
    PendingApproval,
    Initialized,
    Updated,
    Rejected
}

@CordaSerializable
data class AssetIdentifier(
    val assetId: UUID,
    val ledgerId: UUID,
    val status: AssetStatus,
    val proposalId: UUID? = null
) {
    override fun toString(): String {
        return "AssetIdentifier(assetId=$assetId, ledgerId=$ledgerId, status=$status, proposalId=$proposalId)"
    }
}