package com.r3.ncr.api.model

import org.hibernate.annotations.GenericGenerator
import java.time.LocalDateTime
import jakarta.persistence.*

@Entity
@Table(name = "pid_master")
data class PIDMaster(

    @Id
    @Column(name = "id")
    @GeneratedValue(generator = "system-uuid")
    @GenericGenerator(name = "system-uuid", strategy = "uuid2")
    val id: String? = null,

    @Column(name = "pid")
    val productId: String? = null,

    @Column(name = "description")
    val productDescription: String? = null,

    @Column(name = "bucket")
    val productBucket: String? = null,

    @Column(name = "is_processed")
    val isProcessed: Boolean = true,

    @Column(name = "created_at", updatable = false)
    val createdAt: LocalDateTime = LocalDateTime.now(),

    @Column(name = "created_by", updatable = false)
    val createdBy: String? = null,

    @Column(name = "updated_at")
    val updatedAt: LocalDateTime = LocalDateTime.now(),

    @Column(name = "updated_by")
    val updatedBy: String? = null

){
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other == null || javaClass != other.javaClass) return false

        other as PIDMaster

        if (productId != other.productId) return false
        return true
    }

    override fun hashCode(): Int {
        return productId?.hashCode() ?: 0
    }
}