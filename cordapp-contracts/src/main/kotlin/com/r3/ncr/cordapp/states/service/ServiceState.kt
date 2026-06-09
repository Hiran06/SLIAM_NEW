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
import net.corda.core.serialization.CordaSerializable
import java.util.UUID

@BelongsToContract(ServiceContract::class)
data class ServiceState(
    val contractIdentifier: String,
    val serialNbr: String,
    val serviceNbr: String,
    val subLineNbr: String,

    val coverage: String?,
    val serviceStartDate: LocalDate? = null,
    val serviceEndDate: LocalDate? = null,
    val terminationDate: LocalDate? = null,
    val siteId: String? = null,
    val unitPrice: Float = 0.0f,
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

@CordaSerializable
enum class ServiceStatus {
    ACTIVE,
    EXPIRED,
    TERMINATED,
    HOLD,
    ENTERED,
    OTHER,
    PROPOSED
}

@CordaSerializable
enum class SuggestedAction {
    ADD,
    REMOVE
}

@CordaSerializable
data class ServiceData(
    val contractIdentifier: String?,
    val serialNbr: String,
    val serviceNbr: String,
    val subLineNbr: String?,
    val coverage: String? = null,
    val serviceStartDate: LocalDate?,
    val serviceEndDate: LocalDate?,
    val terminationDate: LocalDate? = null,
    val siteId: String? = null,
    val unitPrice: Float?=0f,
    val serviceStatus: ServiceStatus,
    val isSuggested: Boolean = false,
    val suggestedAction: SuggestedAction? = null
)

@CordaSerializable
data class EntitlementWrapper(
    val serialNbr: String,
    val addedServices: List<ServiceData> = emptyList(),
    val removedServices: List<ServiceData> = emptyList()
) {
    fun allServices(): List<ServiceData> = addedServices + removedServices
}


@CordaSerializable
data class ServiceIdentifier(
    val serviceNbr: String,
    val subLineNbr: String,
    val ledgerId: UUID
)