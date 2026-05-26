package com.r3.ncr.api.model

import com.r3.ncr.api.model.enum.ServiceStatus
import com.r3.ncr.cordapp.states.ServiceCategory
import org.hibernate.annotations.GenericGenerator
import java.time.LocalDate
import java.time.LocalDateTime
import jakarta.persistence.*

@Entity
@Table(name = "services")
data class Entitlement(

    @Id
    @Column(name = "id")
    @GeneratedValue(generator = "system-uuid")
    @GenericGenerator(name = "system-uuid", strategy = "uuid2")
    val id: String? = null,

    @Column(name = "subline_nbr")
    val subLineNbr: String? = null,

    @Column(name = "service_nbr")
    val serviceNbr: String? = null,

    @Column(name = "service_category")
    @Enumerated(EnumType.STRING)
    val serviceCategory: ServiceCategory? = ServiceCategory.SERVICE,

    @Column(name = "service_status")
    @Enumerated(EnumType.STRING)
    val serviceStatus: ServiceStatus? = null,

    @Column(name = "service_desc")
    val serviceDesc: String? = null,

    @ManyToOne
    @JoinColumn(name = "contract_id", referencedColumnName = "id", nullable = false)
    var contractId: Contract? = null,

    @ManyToOne
    @JoinColumn(name = "asset_id", referencedColumnName = "id", nullable = false)
    val assetId: Asset? = null,

    @Column(name = "coverage")
    val coverage: String? = null,

    @Column(name = "start_date")
    val startDate: LocalDate? = null,

    @Column(name = "end_date")
    val endDate: LocalDate? = null,

    @Column(name = "unit_price")
    val unitPrice: Float? = null,

    @Column(name = "currency")
    val currency: String? = null,

    @Column(name = "site_id")
    val siteId: String? = null,

    @Column(name = "created_by")
    val createdBy: String = "0",

    @Column(name = "updated_by")
    val updatedBy: String = "0",

    @Column(name = "created_at")
    val createdAt: LocalDateTime = LocalDateTime.now(),

    @Column(name = "updated_at")
    val updatedAt: LocalDateTime = LocalDateTime.now(),

    @Column(name = "auto_update")
    val autoUpdate: Boolean = false,

    @Column(name = "is_active")
    val isactive: Boolean = true,

    @Column(name = "is_deleted")
    val isdeleted: Boolean = false,

    @Column(name = "termination_date")
    val terminationDate: LocalDate? = null,

    ) {

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other == null || javaClass != other.javaClass) return false

        other as Entitlement

        if (contractId?.id != other.contractId?.id) return false
        if (subLineNbr != other.subLineNbr) return false
        if (serviceNbr != other.serviceNbr) return false
        return true
    }

    override fun hashCode(): Int {
        var result = contractId?.hashCode() ?: 0
        result = 31 * result + (subLineNbr?.hashCode() ?: 0)
        result = 31 * result + (serviceNbr?.hashCode() ?: 0)
        return result
    }
}