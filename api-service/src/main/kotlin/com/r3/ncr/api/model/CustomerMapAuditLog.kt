package com.r3.ncr.api.model

import org.hibernate.annotations.GenericGenerator
import java.time.LocalDateTime
import jakarta.persistence.*

@Entity
@Table(name = "customer_map_audit_log")
data class CustomerMapAuditLog (
    @Id
    @Column(name = "id")
    @GeneratedValue(generator = "system-uuid")
    @GenericGenerator(name = "system-uuid", strategy = "uuid2")
    val id: String? = null,

    @Column(name = "file_id")
    val fileId: String? = null,

    @Column(name = "customer_nbr")
    val customerNbr: String,

    @Column(name = "asset_class")
    val assetClass: String,

    @Column(name = "product_id")
    val productId: String?,

    @Column(name = "service_nbr")
    val serviceNbr: String?,

    @Column(name = "service_desc")
    val serviceDescription: String?,

    @Column(name = "annual_rate")
    val annualRate: String?,

    @Column(name = "coverage")
    val coverage: String?,

    @Column(name = "quote_nbr")
    val quoteNbr: String?,

    @Column(name = "uploaded_by")
    val uploadedBy: String,

    @Column(name = "uploaded_at")
    val uploadedAt: LocalDateTime = LocalDateTime.now(),

    @Column(name = "execution_summary")
    val executionSummary: String,

    @Column(name = "execution_status")
    val executionStatus: String
)