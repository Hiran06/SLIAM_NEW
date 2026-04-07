package com.r3.ncr.api.model

import com.r3.ncr.api.model.enum.ServiceStatus
import com.r3.ncr.cordapp.states.contract.ContractCategory
import com.r3.ncr.cordapp.states.contract.ContractStatus
import java.time.LocalDate
import java.time.LocalDateTime
import jakarta.persistence.*
import org.hibernate.annotations.GenericGenerator

@Entity
@Table(name = "asset_services_raw")
data class AssetServicesRaw(


    @Id
    @Column(name = "id")
    @GeneratedValue(generator = "system-uuid")
    @GenericGenerator(name = "system-uuid", strategy = "uuid2")
    val id: String? = null,

    @Column(name="agreement_id")
    val agreementId: String? = null,

    @Column(name = "country")
    val country: String? = null,

    @Column(name = "contract_category")
    @Enumerated(EnumType.STRING)
    val contractCategory: ContractCategory? = null,

    @Column(name = "contract_nbr")
    val contractNbr: String? = null,

    @Column(name = "contract_modifier")
    val contractModifier: String? = null,

    @Column(name = "header_start_date")
    val headerStartDate: LocalDate? = null,

    @Column(name = "header_end_date")
    val headerEndDate: LocalDate? = null,

    @Column(name = "header_status")
    @Enumerated(EnumType.STRING)
    val contractStatus: ContractStatus? = null,

    @Column(name = "customer_nbr")
    val customerNbr: String? = null,

    @Column(name = "service_termination_date")
    val serviceTerminationDate: LocalDate? = null,

    @Column(name = "service_line_number")
    val serviceLineNbr: String? = null,

    @Column(name = "service_nbr")
    val serviceNbr: String? = null,

    @Column(name = "service_status")
    @Enumerated(EnumType.STRING)
    val serviceStatus: ServiceStatus? = null,

    @Column(name = "subline_service_order_id")
    val sublineServiceOrderId: String? = null,

    @Column(name = "subline_nbr")
    val sublineNbr: String?,

    @Column(name = "product_id")
    val productId: String?,

    @Column(name = "subline_status")
    @Enumerated(EnumType.STRING)
    val sublineStatus: ServiceStatus? = null,

    @Column(name = "serial_nbr")
    val serialNbr: String? = null,

    @Column(name = "item_instance")
    val itemInstance: String? = null,

    @Column(name = "ext_ref_nbr")
    val externalReferenceNumber: String? = null,

    @Column(name = "ncr_site_id")
    val ncrSiteId: String? = null,

    @Column(name = "subline_start_date")
    val subLineStartDate: LocalDate?,

    @Column(name = "subline_end_date")
    val subLineEndDate: LocalDate?,

    @Column(name = "subline_termination_date")
    val subLineTerminationDate: LocalDate?,

    @Column(name = "prev_customer_nbr")
    val prevCustomerNbr: String? = null,

    @Column(name = "prev_site_nbr")
    val prevSiteNbr: String? = null,

    @Column(name = "annual_rate")
    val annualRate: String? = null,

    @Column(name = "quote_nbr")
    var quoteNbr: String?,

    @Column(name = "software_key")
    var softwareKey: String?,

    @Column(name = "coverage_code")
    var coverageCode: String?,

    @Column(name = "created_at")
    val createdAt: LocalDateTime,

    @Column(name = "updated_at")
    val updatedAt: LocalDateTime = LocalDateTime.now(),

    @Column(name = "is_processed")
    val isProcessed: Boolean = true
    ) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other == null || javaClass != other.javaClass) return false

        other as AssetServicesRaw

        return (contractNbr == other.contractNbr && contractModifier == other.contractModifier && sublineNbr == other.sublineNbr)
    }

    override fun hashCode(): Int {
        var result = contractNbr?.hashCode() ?: 0
        result = 31 * result + (contractModifier?.hashCode() ?: 0)
        result = 31 * result + (sublineNbr?.hashCode() ?: 0)
        return result
    }

    override fun toString(): String {
        return "AssetServicesRaw(id=$id, itemInstance=$itemInstance, country='$country', productId='$productId', serialNbr='$serialNbr', createdAt=$createdAt, updatedAt=$updatedAt , isProcessed=$isProcessed)"
    }

}