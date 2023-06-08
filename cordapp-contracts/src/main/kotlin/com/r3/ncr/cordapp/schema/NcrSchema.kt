package com.r3.ncr.cordapp.schema

import com.r3.ncr.cordapp.states.asset.*
import com.r3.ncr.cordapp.states.contract.ContractStatus
import net.corda.core.identity.Party
import java.io.Serializable
import java.util.UUID
import net.corda.core.schemas.MappedSchema
import net.corda.core.schemas.PersistentState
import org.hibernate.annotations.GenericGenerator
import java.time.LocalDate
import java.time.LocalDateTime
import java.util.stream.Collectors
import javax.persistence.*

/**
 * The family of schemas for Ncr.
 */
object NcrSchema

private const val TXID = "transaction_id"
private const val OIDX = "output_index"

/**
 * A Ncr schema.
 */
object NcrSchemaV1 : MappedSchema(
    schemaFamily = NcrSchema.javaClass,
    version = 1,
    mappedTypes = listOf(
        PersistentAssetProposal::class.java,
        PersistentAsset::class.java,
        PersistentContract::class.java,
        PersistentContractAsset::class.java
    )
) {

    override val migrationResource: String
        get() = "ncr.changelog-master"

    override fun toString(): String = "${this.javaClass.simpleName}(name=$name, version=$version)"

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (javaClass != other?.javaClass) return false

        other as MappedSchema

        if (version != other.version) return false
        if (mappedTypes != other.mappedTypes) return false
        if (name != other.name) return false

        return true
    }

    override fun hashCode(): Int {
        var result = version
        result = 31 * result + mappedTypes.hashCode()
        result = 31 * result + name.hashCode()
        return result
    }

    @Entity
    @Table(
        name = "asset_states",
        indexes = [Index(name = "asset_id_idx", columnList = "id"), Index(
            name = "item_instance_nbr_idx",
            columnList = "item_instance_nbr"
        )]
    )
    class PersistentAsset(

        @Column(name = "id")
        val id: UUID,

        @Column(name = "status")
        val status: AssetStatus,

        @Column(name = "item_instance_nbr")
        val itemInstanceNbr: String,

        @Column(name = "product_id")
        val productId: String,

        @Column(name = "serial_nbr")
        val serialNbr: String,

        @Column(name = "service_provider_id")
        val serviceProviderId: UUID? = null,

        @Column(name = "customer_id")
        val customerId: String? = null,

        @Column(name = "software_key_id")
        val softwareKeyId: String? = null,

        @Column(name = "site_id")
        val siteId: String? = null,

        @Column(name = "prev_customer_nbr")
        val previousCustomerNbr: String? = null,

        @Column(name = "prev_site_nbr")
        val previousSiteNbr: String? = null,

        @Column(name = "at_destination")
        val atDestination: Boolean = false,

        @Column(name = "retired")
        val retired: Boolean = false,

        @Column(name = "auto_moved")
        val autoMoved: Boolean = false,

        @Column(name = "auto_updated")
        val autoUpdated: Boolean = false,

        @Column(name = "location_updated")
        val locationUpdated: Boolean = false,

        @Column(name = "contract_updated")
        val contractUpdated: Boolean = false,

        @Column(name = "service_updated")
        val serviceUpdated: Boolean = false,

        @Column(name = "owner_updated")
        val ownerUpdated: Boolean = false,

        @Column(name = "action_owner")
        val actionOwner: Party,

        @Column(name = "updated_at")
        val updatedAt: LocalDateTime = LocalDateTime.now(),

        @Column(name = "services")
        @Convert(converter = ListStringConverter::class)
        val services: List<String>? = null,

        @Column(name = "added_services")
        @Convert(converter = ListStringConverter::class)
        val addedServices: List<String>? = null,

        @Column(name = "removed_services")
        @Convert(converter = ListStringConverter::class)
        val removedServices: List<String>? = null,

        @Column(name = "contracts")
        @Convert(converter = ListContractUniqueIdConverter::class)
        val contracts: List<ContractUniqueId>? = null,

        @Column(name = "asset_mcn_status")
        val assetMcnStatus: AssetMcnStatus? = null,

        @Column(name = "end_date")
        val endDate: LocalDate? = null

    ) : PersistentState(), Serializable

    @Entity
    @Table(
        name = "contract_states",
        indexes = [Index(name = "contract_nbr_modifier_idx", columnList = "contract_nbr, contract_modifier")]
    )
    class PersistentContract(

        @Column(name = "ID")
        val id: UUID,

        @Column(name = "contract_nbr")
        val contractNbr: String,

        @Column(name = "contract_modifier")
        val contractModifier: String,

        @Column(name = "customer_id")
        val customerId: String?,

        @Column(name = "status")
        val status: ContractStatus,

        @Column(name = "auto_updated")
        val autoUpdated: Boolean?,

        @Column(name = "asset_updated")
        val assetUpdated: Boolean?,

        @Column(name = "service_updated")
        val serviceUpdated: Boolean?,

        @Column(name = "services")
        @Convert(converter = ListStringConverter::class)
        val services: List<String>?,

        @OrderColumn
        @OneToMany(fetch = FetchType.LAZY, cascade = [CascadeType.PERSIST])
        @JoinColumns(
            JoinColumn(name = TXID, referencedColumnName = TXID),
            JoinColumn(name = OIDX, referencedColumnName = OIDX)
        )
        val assets: MutableSet<PersistentContractAsset> = mutableSetOf(),

        @Column(name = "action_owner")
        val actionOwner: Party,

        @Column(name = "updated_at")
        val updatedAt: LocalDateTime?

    ) : PersistentState(), Serializable

    @Entity
    @Table(name = "contract_states_asset")
    class PersistentContractAsset(

        @Id
        @Column(name = "id", unique = true, nullable = true)
        @GeneratedValue(generator = "system-uuid")
        @GenericGenerator(name = "system-uuid", strategy = "uuid2")
        val id: UUID? = null,

        @Column(name = "asset_id")
        val assetId: String? = null,

        @Column(name = "item_instance_nbr")
        val itemInstanceNbr: String? = null,

        @Column(name = "status")
        val status: AssetMcnStatus? = null,

        @Column(name = "end_date")
        val endDate: LocalDate?,

        @ManyToOne(fetch = FetchType.LAZY)
        @JoinColumns(
            JoinColumn(name = TXID, referencedColumnName = TXID),
            JoinColumn(name = OIDX, referencedColumnName = OIDX)
        )
        val persistentContract: PersistentContract? = null

    )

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
        val serviceProviderId: UUID? = null,

        @Column(name = "customer_id")
        val customerId: String? = null,

        @Column(name = "software_key_id")
        val softwareKeyId: String? = null,

        @Column(name = "site_id")
        val siteId: String? = null,

        @Column(name = "at_destination")
        val atDestination: Boolean?,

        @Column(name = "retired")
        val retired: Boolean?,

        @Column(name = "action")
        val action: AssetProposalAction,

        @Column(name = "action_owner")
        val actionOwner: Party,

        @Column(name = "rejection_reason")
        val rejectionReason: String?,

        @Column(name = "created_at")
        val createdAt: LocalDateTime?,

        @Column(name = "updated_at")
        val updatedAt: LocalDateTime?,

        @Column(name = "services")
        @Convert(converter = ListStringConverter::class)
        val services: List<String>?,

        @Column(name = "contracts")
        @Convert(converter = ListContractUniqueIdConverter::class)
        val contracts: List<ContractUniqueId>?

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
        } else {
            null
        }
    }
}

@Converter
class ListContractUniqueIdConverter : AttributeConverter<List<ContractUniqueId>, String> {
    override fun convertToDatabaseColumn(attribute: List<ContractUniqueId>?): String? {
        return attribute?.stream()
            ?.map { it.contractNbr + "-" + it.contractModifier }
            ?.collect(Collectors.joining(","))
    }

    override fun convertToEntityAttribute(dbData: String?): List<ContractUniqueId>? {
        return dbData?.split(",")?.map {
            val ids = it.split("-")
            val modifier = if (ids.size > 1) {
                ids[1]
            } else ""
            ContractUniqueId(contractNbr = ids[0], contractModifier = modifier)
        }
    }
}
