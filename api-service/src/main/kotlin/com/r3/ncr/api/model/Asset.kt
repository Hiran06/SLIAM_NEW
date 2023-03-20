package com.r3.ncr.api.model

import com.r3.ncr.api.model.enum.AssetType
import com.r3.ncr.cordapp.states.asset.AssetStatus
import java.time.LocalDateTime
import javax.persistence.*

@Entity
@Table(name = "assets")
data class Asset(

    @Id
    @Column(name = "id")
    val id: String?,

    @Column(name = "asset_type")
    val assetType: AssetType? = AssetType.ATM,

    @Column(name = "item_instance")
    val itemInstance: String?,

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

    @Column(name = "is_retired")
    val isretired: Boolean?,

    @Column(name = "status")
    @Enumerated(EnumType.STRING)
    val status: AssetStatus?,

    @Column(name = "at_destination")
    val atDestination: Boolean?,

    @Column(name = "created_by")
    val createdBy: String?,

    @Column(name = "updated_by")
    val updatedBy: String?,

    @Column(name = "created_at")
    val createdAt: LocalDateTime?,

    @Column(name = "updated_at")
    val updatedAt: LocalDateTime?,

    @Column(name = "is_active")
    val isactive: Boolean? = true,

    @Column(name = "is_deleted")
    val isdeleted: Boolean? = false,

    @ManyToOne
    @JoinColumn(name = "customer_id", referencedColumnName = "id", nullable = true)
    val customer: Customer?,

    @ManyToOne
    @JoinColumn(name = "site_id", referencedColumnName = "id", nullable = true)
    val site: Site?,

    @OneToMany(mappedBy = "contract")
    val contracts: Set<ContractAsset>?,

    @OneToMany(cascade = [CascadeType.ALL], orphanRemoval = true)
    @JoinColumn(name = "ASSET_ID")
    val services: Set<Service>?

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
        false,
        null,
        null,
        "0",
        "0",
        LocalDateTime.now(),
        LocalDateTime.now(),
        true,
        false,
        null,
        null,
        null,
        null
    )

    constructor(id: String?) : this(id, "", "")
}