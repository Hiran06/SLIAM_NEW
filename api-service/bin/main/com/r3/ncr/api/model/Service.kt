package com.r3.ncr.api.model

import com.r3.ncr.api.model.enum.ServiceCategory
import java.time.LocalDateTime
import javax.persistence.*

@Entity
@Table(name = "services")
data class Service(

    @Id
    @Column(name = "id")
    val id: String? = null,

    @Column(name = "service_nbr")
    val serviceNbr: String,

    @Column(name = "service_category")
    val serviceCategory: ServiceCategory?,

    @Column(name = "service_desc")
    val serviceDesc: String,

    @ManyToOne
    @JoinColumn(name = "contract_id", referencedColumnName = "id")
    val contract: Contract?,

    @ManyToOne
    @JoinColumn(name = "asset_id", referencedColumnName = "id")
    val asset: Asset?,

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
    constructor(id: String?, serviceNbr: String, contract: Contract, asset: Asset) : this(
        id,
        serviceNbr,
        ServiceCategory.atm_installation,
        "",
        contract,
        asset,
        "0",
        "0",
        LocalDateTime.now(),
        LocalDateTime.now(),
        true,
        false
    )
}