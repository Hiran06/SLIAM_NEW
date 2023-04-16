package com.r3.ncr.cordapp.states.contract

import com.r3.ncr.cordapp.contracts.ContractContract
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
import java.util.*

@BelongsToContract(ContractContract::class)
data class ContractState(
    val status: ContractStatus,
    val contractId: UUID,
    val contractNbr: String,
    val customerId: UUID,
    val assets: List<String> = emptyList(),
    val services: List<ServiceCategory> = emptyList(),

    val actionOwner: String,
    val updatedAt: LocalDateTime?,
    val assetUpdated: Boolean? = false,
    val serviceUpdated: Boolean? = false,

    val ncr: Party,
    val client: Party,

    override val linearId: UniqueIdentifier = UniqueIdentifier()
) : LinearState, QueryableState {

    override val participants: List<Party> = listOf(ncr, client)
    override fun generateMappedObject(schema: MappedSchema): PersistentState {
        if (schema is NcrSchemaV1) {
            return NcrSchemaV1.PersistentContract(
                contractId,
                contractNbr,
                customerId,
                status,
                assetUpdated,
                serviceUpdated,
                services,
                assets,
                actionOwner,
                updatedAt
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
    val contractId: UUID,
    val contractNbr: String,
    val customerId: UUID,
    val assets: List<String> = emptyList(),
    val services: List<ServiceCategory> = emptyList()
)

@CordaSerializable
enum class ContractStatus {
    OffLedgerCreated,
    PendingApproval,
    Initialized,
    OffLedgerUpdated,
    Updated,
    Deleted,
    Expired
}

@CordaSerializable
data class ContractIdentifier(
    val contractId: UUID,
    val ledgerId: UUID,
    val status: ContractStatus
) {
    override fun toString(): String {
        return "ContractIdentifier(contractId=$contractId, ledgerId=$ledgerId, status=$status)"
    }
}