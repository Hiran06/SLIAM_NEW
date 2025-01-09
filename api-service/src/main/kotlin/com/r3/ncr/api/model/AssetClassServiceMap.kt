package com.r3.ncr.api.model

import org.hibernate.annotations.GenericGenerator
import java.math.BigDecimal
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

    @Column(name = "product_id")
    val productId: String?,

    @ManyToOne
    @JoinColumn(name = "service_id", referencedColumnName = "id", nullable = false)
    val serviceId: ServiceType?,

    @Column(name = "service_desc")
    val serviceDescription: String?,

    @Column(name = "annual_rate")
    val annualRate: BigDecimal?,

    @Column(name = "coverage")
    val coverage: String?,

    @Column(name = "quote_nbr")
    val quoteNbr: String?,

    @Column(name = "created_by")
    val createdBy: String,

    @Column(name = "updated_by")
    val updatedBy: String,

    @Column(name = "created_at")
    val createdAt: LocalDateTime?,

    @Column(name = "updated_at")
    val updatedAt: LocalDateTime?,

    @Column(name = "is_processed")
    val isProcessed: Boolean = true,

    @Column(name = "is_active")
    val isactive: Boolean = true,

    @Column(name = "is_deleted")
    val isdeleted: Boolean = false

)