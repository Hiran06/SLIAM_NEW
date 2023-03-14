package com.r3.ncr.cordapp.schema

import com.r3.ncr.cordapp.states.asset.AssetStatus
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
        val atDestination: Boolean = true,

        @Column(name = "is_location_update")
        val isLocationUpdate: Boolean,

        @Column(name = "is_retired")
        val isRetired: Boolean,

        @Column(name = "is_contract_updated")
        val isContractUpdated: Boolean,

        @Column(name = "is_service_updated")
        val isServiceUpdated: Boolean,

        @Column(name = "is_owner_updated")
        val isOwnerUpdated: Boolean,

        @Column(name = "last_service")
        val lastService: LocalDate?,

        @Column(name = "last_update")
        val lastUpdate: LocalDate?,

        @Column(name = "service_ids")
        @Convert(converter = SetStringConverter::class)
        val serviceIds: Set<String>?,

        @Column(name = "contract_ids")
        @Convert(converter = SetStringConverter::class)
        val contractIds: Set<String>?

    ) : PersistentState(), Serializable

    @Entity
    @Table(name = "contracts")
    class PersistentContract(

        @Column(name = "ID")
        val id: UUID,

        @Column(name = "start_date")
        val startDate: LocalDate?,

        @Column(name = "end_date")
        val endDate: LocalDate?,

        @Column(name = "updated_at")
        val updatedAt: LocalDateTime?,

        @Column(name = "service_ids")
        @Convert(converter = SetStringConverter::class)
        val serviceIds: Set<String>?,

        @Column(name = "asset_ids")
        @Convert(converter = SetStringConverter::class)
        val assetIds: Set<String>?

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
