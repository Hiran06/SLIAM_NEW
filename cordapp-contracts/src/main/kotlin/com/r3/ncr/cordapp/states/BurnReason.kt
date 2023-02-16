package com.r3.ncr.cordapp.states

import com.r3.ncr.cordapp.contracts.BurnReasonContract
import com.r3.ncr.cordapp.schema.NcrSchemaV1
import java.util.UUID
import net.corda.core.contracts.BelongsToContract
import net.corda.core.identity.AbstractParty
import net.corda.core.schemas.MappedSchema
import net.corda.core.schemas.PersistentState
import net.corda.core.schemas.QueryableState
import net.corda.core.serialization.CordaSerializable

@BelongsToContract(BurnReasonContract::class)
class BurnReason(
    val sender: AbstractParty,
    val receiver: AbstractParty,
    val id: UUID,
    val burnReason: BurnReasons,
    val basisTokenId: UUID,
    val linkedManawanTokenId: UUID? = null,
    override val participants: List<AbstractParty> = listOf(sender, receiver)
) : QueryableState {

    override fun generateMappedObject(schema: MappedSchema): PersistentState =
        when (schema) {
            is NcrSchemaV1 -> NcrSchemaV1.PersistentBurnReason(
                uuid = id,
                burnReason = burnReason,
                basisTokenId = basisTokenId,
                linkedManawanTokenId = linkedManawanTokenId
            )
            else                -> throw IllegalArgumentException("Unsupported Schema")
        }

    override fun supportedSchemas(): Iterable<MappedSchema> = listOf(NcrSchemaV1)
}

@CordaSerializable
enum class BurnReasons {
    EndOfLife,
    Default,
    EarlyRepayment
}
