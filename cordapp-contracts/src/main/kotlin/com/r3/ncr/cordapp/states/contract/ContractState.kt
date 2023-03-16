package com.r3.ncr.cordapp.states.contract

import com.r3.ncr.cordapp.contracts.ContractContract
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

@BelongsToContract(ContractContract::class)
data class ContractState(
    val status: ContractStatus,
    val contractNbr: String,
    //val contractAttachmentHash: String?,
    val assets: Set<String>?,
    val services: Set<String>,

    val actionOwner: ActionOwner,
    val lastUpdate: LocalDateTime,
    val assetUpdated: Boolean? = false,
    val serviceUpdated: Boolean? = false,

    val owner: Party,
    val client: Party,

    override val linearId: UniqueIdentifier = UniqueIdentifier()
) : LinearState, QueryableState {

    override val participants: List<Party> = listOf(owner, client)
    override fun generateMappedObject(schema: MappedSchema): PersistentState {
        if (schema is NcrSchemaV1) {
            return NcrSchemaV1.PersistentContract(
                linearId.id,
                contractNbr,
                status,
                assetUpdated,
                serviceUpdated,
                services,
                assets,
                actionOwner,
                lastUpdate
            )
        } else
            throw IllegalArgumentException("Unsupported Schema")
    }

    override fun supportedSchemas(): Iterable<MappedSchema> {
        return listOf(NcrSchemaV1)
    }

}


@CordaSerializable
data class ContractData(
    val contractNbr: String,
    //val contractAttachmentHash: AttachmentHash?,
    val assets: Set<String>?,
    val services: Set<String>,
    val updatedAt: LocalDateTime,
    val assetUpdated: Boolean?,
    val serviceUpdated: Boolean?
)

@CordaSerializable
enum class ContractStatus {
    INITIALIZED,
    UPDATED,
    DELETED
}