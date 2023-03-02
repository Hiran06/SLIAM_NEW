package com.r3.ncr.api.model

import com.r3.ncr.api.model.enum.AssetStatus
import com.r3.ncr.api.model.enum.AssetType
import java.time.LocalDateTime
import javax.persistence.*

@Entity
@Table(name = "assets")
data class Asset(

    @Id
    @Column(name = "id")
    val id: String? = null,

    @Column(name = "asset_type", nullable = false)
    val assetType: AssetType? = AssetType.ATM,

    @Column(name = "item_instance", nullable = false)
    val itemInstance: String,

    @Column(name = "manufacturer")
    val manufacturer: String,

    @Column(name = "product_id")
    val productId: String,

    @Column(name = "serial_nbr")
    val serialNbr: String,

    @Column(name = "software_key_id")
    val softwareKeyId: String?,

    @Column(name = "owner")
    val owner: String?,

    @Column(name = "address_line1")
    val addressLine1: String?,

    @Column(name = "address_line2")
    val addressLine2: String?,

    @Column(name = "city")
    val city: String,

    @Column(name = "state")
    val state: String,

    @Column(name = "province")
    val province: String,

    @Column(name = "postal_code")
    val postalCode: String,

    @Column(name = "country")
    val country: String,

    @Column(name = "geotag")
    val geotag: String?,

    @Column(name = "is_retired")
    val isretired: Boolean,

    @Column(name = "status")
    @Enumerated(EnumType.STRING)
    val status: AssetStatus = AssetStatus.Pending,

    @Column(name = "at_destination")
    val atDestination: Boolean = true,

    @Column(name = "created_by")
    val createdBy: String,

    @Column(name = "updated_by")
    val updatedBy: String,

    @Column(name = "created_at")
    val createdAt: LocalDateTime,

    @Column(name = "updated_at")
    val updatedAt: LocalDateTime,

    @Column(name = "is_active")
    val isactive: Boolean = true,

    @Column(name = "is_deleted")
    val isdeleted: Boolean = false,

    @ManyToOne
    @JoinColumn(name = "contract_id", referencedColumnName = "id", nullable = true)
    val contract: Contract?,

    @ManyToOne
    @JoinColumn(name = "customer_id", referencedColumnName = "id", nullable = true)
    val customer: Customer?

) {
    constructor(id: String?, serialNbr: String, productId: String) : this(
        id,
        AssetType.ATM,
        "",
        "",
        productId,
        serialNbr,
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
        false,
        AssetStatus.Pending,
        false,
        "0",
        "0",
        LocalDateTime.now(),
        LocalDateTime.now(),
        true,
        false,
        null,
        null
    )
}