package com.r3.ncr.cordapp.states.asset

import com.r3.ncr.cordapp.contracts.AssetContract
import com.r3.ncr.cordapp.schema.NcrSchemaV1
import net.corda.core.contracts.BelongsToContract
import net.corda.core.contracts.LinearState
import net.corda.core.contracts.StateRef
import net.corda.core.contracts.UniqueIdentifier
import net.corda.core.identity.Party
import net.corda.core.schemas.MappedSchema
import net.corda.core.schemas.PersistentState
import net.corda.core.schemas.QueryableState
import net.corda.core.serialization.CordaSerializable
import java.time.LocalDate
import java.time.LocalDateTime
import java.util.UUID

@BelongsToContract(AssetContract::class)
data class AssetState(

    val status: AssetStatus,
    val ibStatus: IBStatus,
    val assetId: UUID,
    val itemInstanceNbr: String,
    val productId: String,
    val serialNbr: String? = null,
    val customerId: String? = null,
    val serviceProviderId: UUID? = null,
    val siteId: String? = null,
    val country: String? = null,
    val previousCustomerNbr: String? = null,
    val previousSiteNbr: String? = null,
    val softwareKeyId: String? = null,
    val assetClass: String? = null,
    val serviceTag: String? = null,
    val serviceTagUpdateRequestId: String? = null,
    val retired: Boolean = false,
    val autoUpdated: Boolean = false,
    val autoMoved: Boolean = false,
    val atDestination: Boolean = false,
    val services: List<String> = emptyList(),
    val addedServices: List<String> = emptyList(),
    val removedServices: List<String> = emptyList(),
    val contracts: List<ContractUniqueId> = emptyList(),

    val locationUpdated: Boolean = false,
    val contractUpdated: Boolean = false,
    val serviceUpdated: Boolean = false,
    val suggestedServicesUpdated: Boolean = false,
    val ownerUpdated: Boolean = false,
    val otherUpdated: Boolean = false,
    val noAvailableContract: Boolean = false,

    val actionOwner: Party,
    val evolvedBy: String? = null,
    val updatedAt: LocalDateTime = LocalDateTime.now(),
    val assetServiceStatus: AssetServiceStatus? = null,
    val endDate: LocalDate? = null,
    val lastScannedTimeStamp: LocalDate? = null,
    val locationVerificationStatus: AssetLocationVerificationStatus? = null,
    val srRef: String? = null,
    val scanLatitude: String? = null,
    val scanLongitude: String? = null,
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
                customerId = customerId,
                serviceProviderId = serviceProviderId,
                siteId = siteId,
                previousCustomerNbr = previousCustomerNbr,
                previousSiteNbr = previousSiteNbr,
                softwareKeyId = softwareKeyId,
                retired = retired,
                autoUpdated = autoUpdated,
                autoMoved = autoMoved,
                atDestination = atDestination,
                contracts = contracts,
                locationUpdated = locationUpdated,
                contractUpdated = contractUpdated,
                noAvailableContract = noAvailableContract,
                serviceUpdated = serviceUpdated,
                ownerUpdated = ownerUpdated,
                actionOwner = actionOwner,
                updatedAt = updatedAt,
                assetServiceStatus = assetServiceStatus,
                endDate = endDate,
                country = country,
                suggestedServicesUpdated = suggestedServicesUpdated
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
    val assetId: UUID? = null,
    val ibStatus: IBStatus,
    val itemInstanceNbr: String,
    val productId: String,
    val serialNbr: String,
    val siteId: String?,
    val customerId: String?,
    val country: String?,
    val assetServiceStatus: AssetServiceStatus? = null,
    val previousCustomerNbr: String? = null,
    val previousSiteNbr: String? = null,
    val softwareKeyId: String? = null,
    val assetClass: String?,
    val atDestination: Boolean = false,
    val autoUpdated: Boolean = false,
    val retired: Boolean = false,
    val autoMoved: Boolean = false,
    val isServiceUpdate: Boolean = true,
    val isContractUpdate: Boolean = true,
    val noAvailableContract: Boolean = false,
    val services: List<String> = emptyList(),
    val suggestedServicesToAdd: List<String>? = emptyList(),
    val suggestedServicesToRemove: List<String> = emptyList(),
    val serviceReversalStateRef: StateRef? = null,
    val contracts: List<ContractUniqueId> = emptyList(),
    val evolvedBy: String? = null,
    val lastScannedTimeStamp: LocalDate? = null,
    val locationVerificationStatus: AssetLocationVerificationStatus? = null,
    val scanLatitude: String? = null,
    val scanLongitude: String? = null,
    val endDate: LocalDate? = null,
    val srRef: String? = null,
    val serviceTag: String? = null,
    val serviceTagUpdateRequestId: String? = null,
    val nullifySrRef : Boolean = false,
    val nullifyServiceTagUpdateRequestId: Boolean = false
) {
    override fun toString(): String {
        return "AssetData(itemInstanceNbr='$itemInstanceNbr', productId='$productId', serialNbr='$serialNbr', siteId=$siteId, customerId=$customerId, assetServiceStatus=$assetServiceStatus, previousCustomerNbr=$previousCustomerNbr, previousSiteNbr=$previousSiteNbr, softwareKeyId=$softwareKeyId, assetClass=$assetClass, atDestination=$atDestination, autoUpdated=$autoUpdated, retired=$retired, autoMoved=$autoMoved, isServiceUpdate=$isServiceUpdate, isContractUpdate=$isContractUpdate, services=$services, suggestedServicesToAdd=$suggestedServicesToAdd,suggestedServicesToRemove=$suggestedServicesToRemove,serviceReversalStateRef=$serviceReversalStateRef, contracts=$contracts, evolvedBy=$evolvedBy, lastScannedTimeStamp=$lastScannedTimeStamp, locationVerificationStatus=$locationVerificationStatus, scanLatitude=$scanLatitude, scanLongitude=$scanLongitude, noAvailableContract=$noAvailableContract)"
    }
}

@CordaSerializable
enum class AssetStatus {
    Initialized,
    Updated
}

@CordaSerializable
enum class IBStatus {
    I, U, D, OTHER
}

@CordaSerializable
enum class AssetServiceStatus {
    ACTIVE,
    EXPIRED,
    TERMINATED,
    HOLD,
    QA_HOLD,
    WARRANTY,
    OTHER
}

@CordaSerializable
enum class AssetLocationVerificationStatus {
    UnVerified,
    Verified
}

@CordaSerializable
data class AssetIdentifier(
    val assetId: UUID,
    val ledgerId: UUID,
    val status: AssetStatus,
    val proposalId: UUID? = null,
    val contracts: List<ContractUniqueId>? = null
) {
    override fun toString(): String {
        return "AssetIdentifier(assetId=$assetId, ledgerId=$ledgerId, status=$status, proposalId=$proposalId)"
    }
}

@CordaSerializable
data class SingleAssetFlowResponse(
    val itemInstanceNbr: String,
    val assetId: UUID? = null,
    val assetStatus: AssetStatus? = null,
    val ledgerId: UUID? = null,
    val status: AssetProcessingStatus? = null
)

@CordaSerializable
data class SingleAssetMoveFlowResponse(
    val itemInstanceNbr: String,
    val assetId: UUID? = null,
    val assetStatus: AssetStatus? = null,
    val ledgerId: UUID? = null,
    val status: AssetProcessingStatus? = null,
    val scanLatitude: String? = null,
    val scanLongitude: String? = null,
    val lastScannedTimeStamp: LocalDate? = null,
)

@CordaSerializable
data class AssetProcessingStatus(
    val code: Int,
    val msg: String? = null,
    val e: Exception? = null
)

@CordaSerializable
data class ContractUniqueId(
    val contractNbr: String,
    val contractModifier: String
){
    override fun toString(): String {
        return "$contractNbr'-'$contractModifier"
    }
}