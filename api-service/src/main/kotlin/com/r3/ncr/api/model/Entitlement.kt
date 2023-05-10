package com.r3.ncr.api.model

import com.r3.ncr.api.model.enum.ServiceStatus
import com.r3.ncr.cordapp.states.ServiceCategory
import org.hibernate.annotations.GenericGenerator
import java.time.LocalDate
import java.time.LocalDateTime
import javax.persistence.*

@Entity
@Table(name = "services")
data class Entitlement(

    @Id
    @Column(name = "id")
    @GeneratedValue(generator = "system-uuid")
    @GenericGenerator(name = "system-uuid", strategy = "uuid2")
    val id: String? = null,

    @Column(name = "service_nbr")
    val serviceNbr: String?,

    @Column(name = "service_category")
    val serviceCategory: ServiceCategory? = ServiceCategory.SERVICE,

    @Column(name = "service_status")
    val serviceStatus: ServiceStatus?,

    @Column(name = "service_desc")
    val serviceDesc: String?,

    @Column(name = "contract_id")
    val contractId: String?,

    @Column(name = "asset_id")
    val assetId: String?,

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
    val isdeleted: Boolean = false,

    @Column(name = "termination_date")
    val terminationDate: LocalDate? = null

    ) {
    constructor(id: String?, serviceNbr: String?, contractId: String?, assetId: String?) : this(
        id,
        serviceNbr,
        null,
        null,
        null,
        contractId,
        assetId,
        "0",
        "0",
        LocalDateTime.now(),
        LocalDateTime.now(),
        true,
        false
    )

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (javaClass != other?.javaClass) return false

        other as Entitlement

        if (id != other.id) return false
        if (serviceCategory != other.serviceCategory) return false

        return true
    }

    override fun hashCode(): Int {
        var result = id?.hashCode() ?: 0
        result = 31 * result + (serviceNbr?.hashCode() ?: 0)
        return result
    }


}