package com.r3.ncr.api.model

import com.r3.ncr.api.model.enum.ServiceCategory
import org.hibernate.annotations.GenericGenerator
import java.time.LocalDateTime
import javax.persistence.*

@Entity
@Table(name = "contract_assets")
data class ContractAsset(

    @Id
    @Column(name = "id")
    @GeneratedValue(generator = "system-uuid")
    @GenericGenerator(name = "system-uuid", strategy = "uuid2")
    val id: String? = null,

    @ManyToOne
    @JoinColumn(name = "contract_id", referencedColumnName = "id")
    val contract: Contract?,

    @ManyToOne
    @JoinColumn(name = "asset_id", referencedColumnName = "id")
    val asset: Asset?,

    @Column(name = "created_by")
    val createdBy: String? = "0",

    @Column(name = "created_at")
    val createdAt: LocalDateTime = LocalDateTime.now()

){
    constructor(contract: Contract?, asset: Asset?, createdBy: String?) : this(null, contract, asset, createdBy)

}