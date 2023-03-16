package com.r3.ncr.cordapp.schema

import com.r3.ncr.cordapp.states.ActionOwner
import com.r3.ncr.cordapp.states.asset.AssetStatus
import com.r3.ncr.cordapp.states.contract.ContractStatus
import java.io.Serializable
import java.time.LocalDate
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
        PersistentContract::class.java
    )
) {

    override val migrationResource: String?
        get() = "ncr.changelog-master"

    @Entity
    @Table(name = "assets")
    class PersistentAsset(

        @Column(name = "id")
        val id: UUID,

        @Column(name = "status")
        val status: AssetStatus,

        @Column(name = "product_id")
        val productId: String,

        @Column(name = "serial_nbr")
        val serialNbr: String,

        @Column(name = "owner")
        val assetOwner: String?,

        @Column(name = "service_provider_id")
        val serviceProviderId: String?,

        @Column(name = "customer_id")
        val customerId: String?,

        @Column(name = "software_key_id")
        val softwareKeyId: String?,

        @Column(name = "location_id")
        val locationId: String?,

        @Column(name = "at_destination")
        val atDestination: Boolean?,

        @Column(name = "location_updated")
        val locationUpdated: Boolean?,

        @Column(name = "retired")
        val retired: Boolean?,

        @Column(name = "contract_updated")
        val contractUpdated: Boolean?,

        @Column(name = "service_updated")
        val serviceUpdated: Boolean?,

        @Column(name = "owner_updated")
        val ownerUpdated: Boolean?,

        @Column(name = "service_mismatched")
        val serviceMismatched: Boolean = false,

        @Column(name = "action_owner")
        val actionOwner: ActionOwner,

        @Column(name = "last_update")
        val lastUpdate: LocalDateTime?,

        @Column(name = "services")
        @Convert(converter = SetStringConverter::class)
        val services: Set<String>?,

        @Column(name = "contracts")
        @Convert(converter = SetStringConverter::class)
        val contracts: Set<String>?

    ) : PersistentState(), Serializable

    @Entity
    @Table(name = "contracts")
    class PersistentContract(

        @Column(name = "ID")
        val id: UUID,

        @Column(name = "contract_nbr")
        val contractNbr: String,

        @Column(name = "status")
        val status: ContractStatus,

        @Column(name = "asset_updated")
        val assetUpdated: Boolean?,

        @Column(name = "service_updated")
        val serviceUpdated: Boolean?,

        @Column(name = "services")
        @Convert(converter = SetStringConverter::class)
        val services: Set<String>?,

        @Column(name = "assets")
        @Convert(converter = SetStringConverter::class)
        val assets: Set<String>?,

        @Column(name = "action_owner")
        val actionOwner: ActionOwner,

        @Column(name = "last_update")
        val lastUpdate: LocalDateTime?

    ) : PersistentState(), Serializable

}

@Converter
class SetStringConverter : AttributeConverter<Set<String>, String> {
    override fun convertToDatabaseColumn(attribute: Set<String>): String {
        return attribute.stream()
            .map(String::toString)
            .collect(Collectors.joining(","))
    }

    override fun convertToEntityAttribute(dbData: String): Set<String> {
        return HashSet(dbData.split(","))
    }
}
