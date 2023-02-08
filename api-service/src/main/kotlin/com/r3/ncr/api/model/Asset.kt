package com.r3.ncr.api.model

import java.time.LocalDate
import java.time.LocalDateTime
import javax.persistence.*

@Entity
@Table(name = "assets")
data class Asset(

    @Id
    @Column(name = "id")
    val id: String? = null,

    @Column(name = "asset_type")
    val assetType: String,

    @Column(name = "item_instance")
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

    @Column(name = "geotag")
    val geotag: String?,

    @Column(name = "is_retired")
    val isRetired: Boolean,

    @Column(name = "contract_id")
    val contractId: String?,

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

    /*@OneToOne(cascade = [CascadeType.PERSIST, CascadeType.MERGE], orphanRemoval = true)
    @JoinColumn(name = "investor_approval_id", referencedColumnName = "id")
    val approval: Approval? = null*/
) {
    constructor(id: String?, serialNbr: String, productId: String): this(id, "", "", "", productId, serialNbr, "", "", "", false, "", "", "", "", LocalDateTime.now(), LocalDateTime.now())

}