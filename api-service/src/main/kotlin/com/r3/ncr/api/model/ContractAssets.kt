package com.r3.ncr.api.model

import com.r3.ncr.cordapp.states.asset.AssetServiceStatus
import org.hibernate.annotations.GenericGenerator
import java.time.LocalDate
import java.time.LocalDateTime
import javax.persistence.*


@Entity
@Table(name = "contract_assets")
data class ContractAssets(

    @Id
    @Column(name = "id")
    @GeneratedValue(generator = "system-uuid")
    @GenericGenerator(name = "system-uuid", strategy = "uuid2")
    val id: String? = null,

    @Column(name = "contract_id")
    val contractId: String? = null,

    @Column(name = "asset_id")
    val assetId: String? = null,

    @Transient
    val itemInstanceNbr: String? = null,

    @Column(name = "asset_status", length = 10)
    @Enumerated(EnumType.STRING)
    val status: AssetServiceStatus? = null,

    @Column(name = "end_date")
    val endDate: LocalDate? = null,

    @Column(name = "created_by")
    val createdBy: String? = "0",

    @Column(name = "updated_by")
    val updatedBy: String? = "0",

    @Column(name = "created_at")
    val createdAt: LocalDateTime? = LocalDateTime.now(),

    @Column(name = "updated_at")
    val updatedAt: LocalDateTime? = LocalDateTime.now(),

    @Column(name = "is_active")
    val isactive: Boolean = true,

    @Column(name = "is_deleted")
    val isdeleted: Boolean = false,

    @Column(name = "file_id")
    val fileId: String? = null,

    @Column(name = "recent")
    val recent: Boolean = false

)