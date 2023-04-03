package com.r3.ncr.cordapp.schema

import com.r3.ncr.cordapp.states.ServiceCategory
import com.r3.ncr.cordapp.states.asset.AssetProposalAction
import com.r3.ncr.cordapp.states.asset.AssetProposalStatus
import com.r3.ncr.cordapp.states.asset.AssetStatus
import com.r3.ncr.cordapp.states.contract.ContractProposalAction
import com.r3.ncr.cordapp.states.contract.ContractProposalStatus
import com.r3.ncr.cordapp.states.contract.ContractStatus
import java.io.Serializable
import java.util.UUID
import net.corda.core.schemas.MappedSchema
import net.corda.core.schemas.PersistentState
import java.time.LocalDateTime
import java.util.stream.Collectors
import javax.persistence.*

/**
 * The family of schemas for Ncr.
 */
object NcrSchema

/**
 * A Ncr schema.
 */
object NcrSchemaV1 : MappedSchema(
    schemaFamily = NcrSchema.javaClass,
    version = 1,
    mappedTypes = listOf(
        PersistentAsset::class.java,
        PersistentContract::class.java,
        PersistentAssetProposal::class.java,
        PersistentContractProposal::class.java
    )
) {

    override val migrationResource: String?
        get() = "ncr.changelog-master"

    @Entity
    @Table(name = "asset_states")
    class PersistentAsset(

        @Column(name = "id")
        val id: UUID,

        @Column(name = "status")
        val status: AssetStatus,

        @Column(name = "product_id")
        val productId: String,

        @Column(name = "serial_nbr")
        val serialNbr: String,

        @Column(name = "service_provider_id")
        val serviceProviderId: UUID?,

        @Column(name = "customer_id")
        val customerId: UUID?,

        @Column(name = "software_key_id")
        val softwareKeyId: String?,

        @Column(name = "site_id")
        val siteId: UUID?,

        @Column(name = "at_destination")
        val atDestination: Boolean?,

        @Column(name = "retired")
        val retired: Boolean?,

        @Column(name = "location_updated")
        val locationUpdated: Boolean?,

        @Column(name = "contract_updated")
        val contractUpdated: Boolean?,

        @Column(name = "service_updated")
        val serviceUpdated: Boolean?,

        @Column(name = "owner_updated")
        val ownerUpdated: Boolean?,

        @Column(name = "service_mismatched")
        val serviceMismatched: Boolean = false,

        @Column(name = "action_owner")
        val actionOwner: String,

        @Column(name = "updated_at")
        val updatedAt: LocalDateTime?,

        @Column(name = "services")
        @Convert(converter = ServiceCategoryConverter::class)
        val services: List<ServiceCategory>?,

        @Column(name = "contracts")
        @Convert(converter = ListStringConverter::class)
        val contracts: List<String>?

    ) : PersistentState(), Serializable

    @Entity
    @Table(name = "contract_states")
    class PersistentContract(

        @Column(name = "ID")
        val id: UUID,

        @Column(name = "contract_nbr")
        val contractNbr: String,

        @Column(name = "customer_id")
        val customerId: UUID?,

        @Column(name = "status")
        val status: ContractStatus,

        @Column(name = "asset_updated")
        val assetUpdated: Boolean?,

        @Column(name = "service_updated")
        val serviceUpdated: Boolean?,

        @Column(name = "services")
        @Convert(converter = ServiceCategoryConverter::class)
        val services: List<ServiceCategory>?,

        @Column(name = "assets")
        @Convert(converter = ListStringConverter::class)
        val assets: List<String>?,

        @Column(name = "action_owner")
        val actionOwner: String,

        @Column(name = "updated_at")
        val updatedAt: LocalDateTime?

    ) : PersistentState(), Serializable

    @Entity
    @Table(name = "asset_proposals")
    class PersistentAssetProposal(

        @Column(name = "id")
        val id: UUID,

        @Column(name = "status")
        val status: AssetProposalStatus,

        @Column(name = "asset_id")
        val assetId: UUID,

        @Column(name = "service_provider_id")
        val serviceProviderId: UUID?,

        @Column(name = "customer_id")
        val customerId: UUID?,

        @Column(name = "software_key_id")
        val softwareKeyId: String?,

        @Column(name = "site_id")
        val siteId: UUID?,

        @Column(name = "at_destination")
        val atDestination: Boolean?,

        @Column(name = "retired")
        val retired: Boolean?,

        @Column(name = "action")
        val action: AssetProposalAction,

        @Column(name = "action_owner")
        val actionOwner: String,

        @Column(name = "rejection_reason")
        val rejectionReason: String?,

        @Column(name = "created_at")
        val createdAt: LocalDateTime?,

        @Column(name = "updated_at")
        val updatedAt: LocalDateTime?,

        @Column(name = "services")
        @Convert(converter = ServiceCategoryConverter::class)
        val services: List<ServiceCategory>?,

        @Column(name = "contracts")
        @Convert(converter = ListStringConverter::class)
        val contracts: List<String>?

    ) : PersistentState(), Serializable

    @Entity
    @Table(name = "contract_proposals")
    class PersistentContractProposal(

        @Column(name = "ID")
        val id: UUID,

        @Column(name = "status")
        val status: ContractProposalStatus,

        @Column(name = "contract_id")
        val contractId: UUID,

        @Column(name = "customer_id")
        val customerId: UUID?,

        @Column(name = "services")
        @Convert(converter = ServiceCategoryConverter::class)
        val services: List<ServiceCategory>?,

        @Column(name = "assets")
        @Convert(converter = ListStringConverter::class)
        val assets: List<String>?,

        @Column(name = "action")
        val action: ContractProposalAction,

        @Column(name = "action_owner")
        val actionOwner: String,

        @Column(name = "rejection_reason")
        val rejectionReason: String?,

        @Column(name = "created_at")
        val createdAt: LocalDateTime?,

        @Column(name = "updated_at")
        val updatedAt: LocalDateTime?

        ) : PersistentState(), Serializable

}

@Converter
class ListStringConverter : AttributeConverter<List<String>, String> {
    override fun convertToDatabaseColumn(attribute: List<String>?): String? {
        return attribute?.stream()
            ?.map(String::toString)
            ?.collect(Collectors.joining(","))
    }

    override fun convertToEntityAttribute(dbData: String?): List<String>? {
        return if (dbData != null) {
            ArrayList(dbData.split(","))
        }else{
            null
        }
    }
}

@Converter
class ServiceCategoryConverter : AttributeConverter<List<ServiceCategory>, String> {
    override fun convertToDatabaseColumn(attribute: List<ServiceCategory>?): String? {
        return attribute?.stream()
            ?.map(ServiceCategory::toString)
            ?.collect(Collectors.joining(","))
    }

    override fun convertToEntityAttribute(dbData: String?): List<ServiceCategory>? {
        return if (dbData != null) {
            ArrayList(dbData.split(",")).map{ ServiceCategory.valueOf(it)}
        }else{
            null
        }
    }
}
