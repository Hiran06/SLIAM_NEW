/*
package com.r3.ncr.cordapp.states

import com.r3.ncr.cordapp.contracts.ContractContract
import com.r3.ncr.cordapp.schema.NcrSchemaV1
import java.util.UUID
import net.corda.core.contracts.BelongsToContract
import net.corda.core.contracts.LinearState
import net.corda.core.contracts.UniqueIdentifier
import net.corda.core.identity.AbstractParty
import net.corda.core.schemas.MappedSchema
import net.corda.core.schemas.PersistentState
import net.corda.core.schemas.QueryableState
import java.time.LocalDate
import java.time.LocalDateTime

@BelongsToContract(ContractContract::class)
class ContractState(
    val id: UUID,
    val ncr: AbstractParty,
    val client: AbstractParty,
    val startDate: LocalDate?,
    val endDate: LocalDate?,
    //val assets: Set<AssetId>?,
    //val services: Set<Service>,
    val updatedAt: LocalDateTime,

    override val linearId: UniqueIdentifier = UniqueIdentifier()
) : LinearState, QueryableState {

    override val participants: List<AbstractParty> = listOf(ncr, client)

    override fun generateMappedObject(schema: MappedSchema): PersistentState =
        when (schema) {
            is NcrSchemaV1 -> NcrSchemaV1.PersistentContract(
                uuid = id,
                startDate = startDate,
                endDate = endDate,
                updatedAt = updatedAt
            )
            else -> throw IllegalArgumentException("Unsupported Schema")
        }

    override fun supportedSchemas(): Iterable<MappedSchema> = listOf(NcrSchemaV1)
}
*/
