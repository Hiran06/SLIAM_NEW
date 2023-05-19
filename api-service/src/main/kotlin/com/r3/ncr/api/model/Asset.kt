package com.r3.ncr.api.model

import com.r3.ncr.api.model.enum.AssetType
import com.r3.ncr.cordapp.states.asset.AssetStatus
import java.time.LocalDate
import java.time.LocalDateTime
import javax.persistence.*

@Entity
@Table(name = "assets")
data class Asset(

    @Id
    @Column(name = "id")
    val id: String?,

    @Column(name = "asset_type")
    val assetType: AssetType? = AssetType.ATM,

    @Column(name = "item_instance")
    val itemInstance: String?,

    @Column(name = "manufacturer")
    val manufacturer: String?,

    @Column(name = "product_id")
    val productId: String?,

    @Column(name = "serial_nbr")
    val serialNbr: String?,

    @Column(name = "software_key_id")
    val softwareKeyId: String?,

    @Column(name = "owner")
    val owner: String?,

    @Column(name = "is_retired")
    val isretired: Boolean?,

    @Column(name = "status")
    @Enumerated(EnumType.STRING)
    val status: AssetStatus = AssetStatus.PendingApproval,

    @Column(name = "at_destination")
    val atDestination: Boolean?,

    @Column(name = "created_by")
    val createdBy: String?,

    @Column(name = "updated_by")
    val updatedBy: String?,

    @Column(name = "created_at")
    val createdAt: LocalDateTime?,

    @Column(name = "updated_at")
    val updatedAt: LocalDateTime?,

    @Column(name = "is_active")
    val isactive: Boolean? = true,

    @Column(name = "is_deleted")
    val isdeleted: Boolean? = false,

    @ManyToOne
    @JoinColumn(name = "customer_id", referencedColumnName = "id", nullable = true)
    val customer: Customer?,

    @ManyToOne
    @JoinColumn(name = "service_provider_id", referencedColumnName = "id", nullable = true)
    val serviceProvider: ServiceProvider?,

    @ManyToOne
    @JoinColumn(name = "site_id", referencedColumnName = "id", nullable = true)
    val site: Site?,

    @ManyToMany(mappedBy = "assets", fetch = FetchType.LAZY)
    val contracts: MutableSet<Contract> = mutableSetOf(),

    @OneToMany(cascade = [CascadeType.ALL], orphanRemoval = true, fetch = FetchType.LAZY)
    @JoinColumn(name = "ASSET_ID")
    val entitlements: MutableSet<Entitlement> = mutableSetOf(),

    @Column(name = "scan_latitude")
    val scanLatitude: String? = null,

    @Column(name = "scan_longitude")
    val scanLongitude: String? = null,

    @Column(name = "file_id")
    val fileId: String? = null,

    @Column(name = "ledger_id")
    val ledgerId: String? = null,

    @Column(name = "action_required")
    val actionRequired: Boolean = false,

    @Column(name = "location_mismatched")
    val locationMismatched: Boolean = false,

    @Column(name = "missing_attributes")
    val missingAttributes: String? = null,

    @Column(name = "service_mismatched")
    val serviceMismatched: Boolean = false,

    @Column(name = "mismatch_contract")
    val mismatchedContractNbrs: String? = null,

    @Column(name = "prev_customer_nbr")
    val previousCustomerNbr: String? = null,

    @Column(name = "prev_site_nbr")
    val previousSiteNbr: String? = null,

    @Column(name = "termination_date")
    val terminationDate: LocalDate? = null,

    @Column(name = "service_tag")
    val serviceTag: String? = null,

    @Column(name = "asset_description")
    val assetDescription: String? = null,

    @Column(name = "external_ref_nbr")
    val externalRefNbr: String? = null,

    @Column(name = "auto_moved")
    val autoMoved: Boolean = false,

    @Column(name = "new_location_scan")
    val newLocationScan: Boolean = false

) {
    constructor(id: String?, serialNbr: String, productId: String) : this(
        id,
        AssetType.ATM,
        "",
        "",
        productId,
        serialNbr,
        "",
        "",
        false,
        AssetStatus.PendingApproval,
        null,
        "0",
        "0",
        LocalDateTime.now(),
        LocalDateTime.now(),
        true,
        false,
        null,
        null,
        null
    )

    constructor(id: String?) : this(id, "", "")

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (javaClass != other?.javaClass) return false

        other as Asset

        if (assetType != other.assetType) return false
        if (productId != other.productId) return false
        if (serialNbr != other.serialNbr) return false

        return true
    }

    override fun hashCode(): Int {
        var result = assetType?.hashCode() ?: 0
        result = 31 * result + (productId?.hashCode() ?: 0)
        result = 31 * result + (serialNbr?.hashCode() ?: 0)
        result = 31 * result + (itemInstance?.hashCode() ?: 0)
        result = 31 * result + (softwareKeyId?.hashCode() ?: 0)
        result = 31 * result + (manufacturer?.hashCode() ?: 0)
        return result
    }

    override fun toString(): String {
        return "Asset(id=$id, assetType=$assetType, itemInstance=$itemInstance, manufacturer='$manufacturer', productId='$productId', serialNbr='$serialNbr', softwareKeyId=$softwareKeyId, owner=$owner, isretired=$isretired, status=$status, atDestination=$atDestination, createdBy=$createdBy, updatedBy=$updatedBy, createdAt=$createdAt, updatedAt=$updatedAt, isactive=$isactive, isdeleted=$isdeleted, customer=$customer)"
    }

}