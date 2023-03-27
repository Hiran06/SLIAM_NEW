package com.r3.ncr.api.model

import org.hibernate.annotations.GenericGenerator
import java.time.LocalDateTime
import javax.persistence.*

@Entity
@Table(name = "service_providers")
data class ServiceProvider(

    @Id
    @Column(name = "id")
    @GeneratedValue(generator = "system-uuid")
    @GenericGenerator(name = "system-uuid", strategy = "uuid2")
    val id: String? = null,

    @Column(name = "provider_nbr")
    val providerNbr: String,

    @Column(name = "provider_name")
    val providerName: String,

    @Column(name = "primary_email")
    val primaryEmail: String?,

    @Column(name = "primary_phone")
    val primaryPhone: String?,

    @Column(name = "address_line1")
    val addressLine1: String?,

    @Column(name = "address_line2")
    val addressLine2: String?,

    @Column(name = "state")
    val state: String?,

    @Column(name = "city")
    val city: String?,

    @Column(name = "province")
    val province: String?,

    @Column(name = "postal_code")
    val postalCode: String?,

    @Column(name = "county")
    val county: String?,

    @Column(name = "country")
    val country: String?,

    @Column(name = "created_by")
    val createdBy: String,

    @Column(name = "updated_by")
    val updatedBy: String,

    @Column(name = "created_at")
    val createdAt: LocalDateTime?,

    @Column(name = "updated_at")
    val updatedAt: LocalDateTime?,

    @Column(name = "is_active")
    val isactive: Boolean = true,

    @Column(name = "is_deleted")
    val isdeleted: Boolean = false,

    @OneToMany(
        targetEntity = Asset::class,
        mappedBy = "customer",
        fetch = FetchType.LAZY,
        cascade = [CascadeType.PERSIST, CascadeType.MERGE],
        orphanRemoval = true
    )
    var assets: MutableSet<Asset> = mutableSetOf()

) {
    constructor(id: String?) : this(
        id,
        "",
        "",
        "",
        "",
        "",
        "",
        "",
        "",
        "",
        "",
        "",
        "",
        "",
        "",
        LocalDateTime.now(),
        LocalDateTime.now(),
        true,
        false
    )

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (javaClass != other?.javaClass) return false

        other as ServiceProvider

        if (providerNbr != other.providerNbr) return false

        return true
    }

    override fun hashCode(): Int {
        return providerNbr.hashCode()
    }

}