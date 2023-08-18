package com.r3.ncr.cordapp.states.contract

import com.r3.ncr.cordapp.contracts.ContractContract
import com.r3.ncr.cordapp.schema.NcrSchemaV1
import com.r3.ncr.cordapp.states.asset.AssetServiceStatus
import net.corda.core.contracts.BelongsToContract
import net.corda.core.contracts.LinearState
import net.corda.core.contracts.UniqueIdentifier
import net.corda.core.identity.Party
import net.corda.core.schemas.MappedSchema
import net.corda.core.schemas.PersistentState
import net.corda.core.schemas.QueryableState
import net.corda.core.serialization.CordaSerializable
import java.time.LocalDate
import java.time.LocalDateTime
import java.util.*

@BelongsToContract(ContractContract::class)
data class ContractState(
    val status: ContractStatus,
    val contractId: UUID,
    val contractNbr: String,
    val contractModifier: String,
    val customerId: String,
    val assets: List<ContractAssetRecord> = emptyList(),
    val services: List<String> = emptyList(),
    val addedServices: List<String> = emptyList(),
    val removedServices: List<String> = emptyList(),
    val actionOwner: Party,
    val updatedAt: LocalDateTime = LocalDateTime.now(),
    val autoUpdated: Boolean = false,
    val assetUpdated: Boolean = false,
    val serviceUpdated: Boolean = false,
    val statusUpdated: Boolean = false,
    val evolvedBy: String? = null,

    val ncr: Party,
    val client: Party,

    override val linearId: UniqueIdentifier = UniqueIdentifier()
) : LinearState, QueryableState {

    override val participants: List<Party> = listOf(ncr, client)
    override fun generateMappedObject(schema: MappedSchema): PersistentState {
        if (schema is NcrSchemaV1) {
            val persistentContract = NcrSchemaV1.PersistentContract(
                id = contractId,
                contractNbr = contractNbr,
                contractModifier = contractModifier,
                customerId = customerId,
                status = status,
                autoUpdated = autoUpdated,
                assetUpdated = assetUpdated,
                serviceUpdated = serviceUpdated,
                actionOwner = actionOwner,
                updatedAt = updatedAt
            )

            assets.map {
                persistentContract.assets.add(
                    NcrSchemaV1.PersistentContractAsset(
                        assetId = it.assetId,
                        itemInstanceNbr = it.itemInstanceNbr,
                        status = it.status,
                        endDate = it.endDate,
                        persistentContract = persistentContract
                    )
                )
            }
            return persistentContract
        } else
            throw IllegalArgumentException("Unsupported Schema")
    }

    override fun supportedSchemas(): Iterable<MappedSchema> {
        return listOf(NcrSchemaV1)
    }

}

@CordaSerializable
data class ContractData(
    val status: ContractStatus,
    val contractNbr: String,
    val contractModifier: String,
    val autoUpdated: Boolean = false,
    val customerId: String,
    val assets: List<ContractAssetRecord> = listOf(
        ContractAssetRecord(
            UUID.randomUUID().toString(),
            Random().nextInt(999999999).toString(),
            AssetServiceStatus.ACTIVE,
            LocalDate.now()
        ),
        ContractAssetRecord(
            UUID.randomUUID().toString(),
            Random().nextInt(999999999).toString(),
            AssetServiceStatus.ACTIVE,
            LocalDate.now()
        )
    ),
    val services: List<String> = listOf("3144-SERV-4143", "2144-SERV-4143", "1144-SERV-4143"),
    val evolvedBy: String
)

@CordaSerializable
enum class ContractStatus {
    ACTIVE,
    EXPIRED,
    TERMINATED,
    HOLD,
    QA_HOLD,
    OTHER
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

@CordaSerializable
data class ContractAssetRecord(
    val assetId: String? = null,
    val itemInstanceNbr: String? = null,
    val status: AssetServiceStatus? = null,
    val endDate: LocalDate?
)