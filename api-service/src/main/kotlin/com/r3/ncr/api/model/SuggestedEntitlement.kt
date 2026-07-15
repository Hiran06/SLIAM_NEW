package com.r3.ncr.api.model

import com.r3.ncr.api.model.enum.RecommendedEntitlementAction
import com.r3.ncr.api.model.enum.ServiceStatus
import com.r3.ncr.cordapp.states.ServiceCategory
import org.hibernate.annotations.GenericGenerator
import java.time.LocalDate
import java.time.LocalDateTime
import jakarta.persistence.*

@Entity
@Table(name = "suggested_entitlements")
data class SuggestedEntitlement(

    @Id
    @Column(name = "id")
    @GeneratedValue(generator = "system-uuid")
    @GenericGenerator(name = "system-uuid", strategy = "uuid2")
    val id: String? = null,

    @Column(name = "service_nbr")
    val serviceNbr: String?,

    @Column(name = "subline_nbr")
    val subLineNbr: String? = null,

    @Column(name = "service_category")
    @Enumerated(EnumType.STRING)
    val serviceCategory: ServiceCategory? = ServiceCategory.SERVICE,

    @Column(name = "service_status")
    @Enumerated(EnumType.STRING)
    val serviceStatus: ServiceStatus? = null,

    @Column(name = "service_desc")
    val serviceDesc: String? = null,

    @Column(name = "contract_id")
    val contractId: String? = null,

    @Column(name = "asset_id")
    val assetId: String? = null,

    @Column(name = "created_by")
    val createdBy: String = "0",

    @Column(name = "updated_by")
    val updatedBy: String = "0",

    @Column(name = "inserted_by_fileId")
    val insertedByFileId: String? = null,

    @Column(name = "updated_by_fileId")
    val updatedByFileId: String? = null,

    @Column(name = "created_at")
    val createdAt: LocalDateTime = LocalDateTime.now(),

    @Column(name = "updated_at")
    val updatedAt: LocalDateTime = LocalDateTime.now(),

    @Column(name = "auto_update")
    val autoUpdate: Boolean = false,

    @Column(name = "is_active")
    val isactive: Boolean = true,

    @Column(name ="active_in_view")
    val activeInView: Boolean = true,

    @Column(name = "termination_date")
    val terminationDate: LocalDate? = null,

    @Column(name = "recent")
    val recent: Boolean = false,

    @Column(name = "recommended_action")
    @Enumerated(EnumType.STRING)
    val recommendedAction: RecommendedEntitlementAction,

    @Column(name = "nac_flag")
    val nacFlag: Boolean = false

    ) {

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other == null || javaClass != other.javaClass) return false

        other as SuggestedEntitlement

        if (serviceNbr != other.serviceNbr) return false
        if (recommendedAction != other.recommendedAction) return false
        return true
    }

    override fun hashCode(): Int {
        return serviceNbr?.hashCode() ?: 0
    }


}