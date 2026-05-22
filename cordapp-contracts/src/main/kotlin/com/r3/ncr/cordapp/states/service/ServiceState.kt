package com.r3.ncr.cordapp.states.service

import com.r3.ncr.cordapp.contracts.ServiceContract
import com.r3.ncr.cordapp.schema.NcrSchemaV1
import net.corda.core.contracts.BelongsToContract
import net.corda.core.contracts.LinearState
import net.corda.core.contracts.UniqueIdentifier
import net.corda.core.identity.Party
import net.corda.core.schemas.MappedSchema
import net.corda.core.schemas.PersistentState
import net.corda.core.schemas.QueryableState
import java.time.LocalDate

@BelongsToContract(ServiceContract::class)
data class ServiceState(
    val contractIdentifier: String,
    val serialNbr: String,
    val serviceNbr: String,
    val subLineNbr: String,
    val coverage: String?,
    val serviceStartDate: LocalDate,
    val serviceEndDate: LocalDate,
    val siteId: String?,
    val unitPrice: Float,
    val currency: String,
    val serviceStatus: ServiceStatus,
    val isSuggested: Boolean = false,
    val suggestedAction: SuggestedAction? = null,

    val ncr: Party,
    val client: Party,
    override val linearId: UniqueIdentifier = UniqueIdentifier()
): LinearState, QueryableState {
    override val participants: List<Party> = listOf(ncr, client)
    override fun generateMappedObject(schema: MappedSchema): PersistentState {
        if (schema is NcrSchemaV1) {
            return NcrSchemaV1.PersistentService(
                contractIdentifier = contractIdentifier,
                serialNbr = serialNbr,
                serviceNbr = serviceNbr,
                subLineNbr = subLineNbr,
                coverage = coverage,
                serviceStartDate = serviceStartDate,
                serviceEndDate = serviceEndDate,
                siteId = siteId,
                unitPrice = unitPrice,
                currency = currency,
                serviceStatus = serviceStatus.name,
                isSuggested = isSuggested,
                suggestedAction = suggestedAction?.name
            )
        } else
            throw IllegalArgumentException("Unsupported Schema")
    }

    override fun supportedSchemas(): Iterable<MappedSchema> {
        return listOf(NcrSchemaV1)
    }
}

enum class ServiceStatus {
    ACTIVE,
    EXPIRED,
    TERMINATED,
    HOLD,
    ENTERED,
    OTHER,
    PROPOSED
}

enum class SuggestedAction {
    ADD,
    REMOVE
}