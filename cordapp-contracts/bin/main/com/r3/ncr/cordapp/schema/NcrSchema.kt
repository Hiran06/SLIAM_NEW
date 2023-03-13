package com.r3.ncr.cordapp.schema

import java.io.Serializable
import java.time.LocalDate
import java.util.UUID
import net.corda.core.schemas.MappedSchema
import net.corda.core.schemas.PersistentState
import java.time.LocalDateTime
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

        @Column(name = "product_id")
        val productId: String,

        @Column(name = "serial_nbr")
        val serialNbr: String,

        @Column(name = "service_provider")
        val serviceProviderId: String?,

        @Column(name = "software_key_id")
        val softwareKeyId: String?,

        @Column(name = "contract_id")
        val contractId: String?,

        @Column(name = "location_id")
        val locationId: String?,

        @Column(name = "is_address_update")
        val isAddressUpdate: Boolean,

        @Column(name = "is_geotag_update")
        val isGeotagUpdate: Boolean,

        @Column(name = "at_destination")
        val atDestination: Boolean = true,

        @Column(name = "is_retired")
        val isRetired: Boolean,

        @Column(name = "last_service")
        val lastService: LocalDate,

        @Column(name = "updated_at")
        val updatedAt: LocalDateTime,

        @Column(name = "owner")
        val owner: String?,

        @Column(name = "customer_id")
        val client: String?

    ) : PersistentState(), Serializable

    @Entity
    @Table(name = "contracts")
    class PersistentContract(

        @Column(name = "ID")
        val uuid: UUID,

        @Column(name = "start_date")
        val startDate: LocalDate?,

        @Column(name = "end_date")
        val endDate: LocalDate?,

        @Column(name = "updated_at")
        val updatedAt: LocalDateTime?

    ) : PersistentState(), Serializable

}