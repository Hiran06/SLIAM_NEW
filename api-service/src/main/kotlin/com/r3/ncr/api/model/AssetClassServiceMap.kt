package com.r3.ncr.api.model

import org.hibernate.annotations.GenericGenerator
import java.time.LocalDateTime
import javax.persistence.*

@Entity
@Table(name = "asset_class_service_map")
data class AssetClassServiceMap(

    @Id
    @Column(name = "id")
    @GeneratedValue(generator = "system-uuid")
    @GenericGenerator(name = "system-uuid", strategy = "uuid2")
    val id: String? = null,

    @Column(name = "customer_nbr")
    val customerNbr: String,

    @Column(name = "asset_class")
    val assetClass: String,

    @Column(name = "SERVICE_ID")
    val serviceId: String?,

    @Column(name = "SERVICE_DESC")
    val serviceDescription: String?,

    @Column(name = "ANNUAL_RATE")
    val annualRate: String?,

    @Column(name = "COVERAGE")
    val coverage: String?,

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
    val isdeleted: Boolean = false

)