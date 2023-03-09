package com.r3.ncr.cordapp.states

import com.r3.ncr.cordapp.contracts.ContractContract
import com.r3.ncr.cordapp.schema.NcrSchemaV1
import java.util.UUID
import net.corda.core.contracts.BelongsToContract
import net.corda.core.identity.AbstractParty
import net.corda.core.schemas.MappedSchema
import net.corda.core.schemas.PersistentState
import net.corda.core.schemas.QueryableState
import java.time.LocalDate
import java.time.LocalDateTime

@BelongsToContract(ContractContract::class)
class ContractState(
    val ncr: AbstractParty,
    val client: AbstractParty,
    val id: UUID,
    val contractNbr: String,
    val startDate: LocalDate?,
    val endDate: LocalDate?,
    //val assets: Set<Tuple<ContractId,LocationUUID>>?,
    //val locations: Set<Location>,
    //val services: Set<Service>,
    val updatedAt: LocalDateTime,
    val createdAt: LocalDateTime,

    override val participants: List<AbstractParty> = listOf(ncr, client)
) : QueryableState {

    override fun generateMappedObject(schema: MappedSchema): PersistentState =
        when (schema) {
            is NcrSchemaV1 -> NcrSchemaV1.PersistentContract(
                uuid = id,
                contractNbr = contractNbr,
                startDate = startDate,
                endDate = endDate,
                createdAt = createdAt,
                updatedAt = updatedAt
            )
            else -> throw IllegalArgumentException("Unsupported Schema")
        }

    override fun supportedSchemas(): Iterable<MappedSchema> = listOf(NcrSchemaV1)
}
