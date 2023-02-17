package com.r3.ncr.api.model

import org.hibernate.annotations.GenericGenerator
import java.time.LocalDateTime
import javax.persistence.*

@Entity
@Table(name = "assets")
data class Asset(

    @Id
    @Column(name = "id")
    val id: String? = null,

    @Column(name = "asset_type", nullable = false)
    val assetType: String? = "ATM",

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

    @Column(name = "contract_id", nullable = true)
    val contract: String?,

    @Column(name = "status")
    val status: String,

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
    val isdeleted: Boolean = false

) {
    constructor(id: String?, serialNbr: String, productId: String): this(id, "", "", "", productId, serialNbr, "", "", "", "", "", "", "", "", "", "", false, "", "", "", "", LocalDateTime.now(), LocalDateTime.now())

}