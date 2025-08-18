package com.r3.ncr.api.model

import org.hibernate.annotations.GenericGenerator
import java.time.LocalDateTime
import jakarta.persistence.*

@Entity
@Table(name = "service_types")
data class ServiceType(

    @Id
    @Column(name = "id")
    @GeneratedValue(generator = "system-uuid")
    @GenericGenerator(name = "system-uuid", strategy = "uuid2")
    val id: String? = null,

    @Column(name = "service_nbr")
    val serviceNbr: String? = null,

    @Column(name = "service_type")
    val serviceType: String? = null,

    @Column(name = "service_description")
    val serviceDescription: String? = null,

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

        other as ServiceType

        if (serviceNbr != other.serviceNbr) return false
        return true
    }

    override fun hashCode(): Int {
        return serviceNbr?.hashCode() ?: 0
    }
}