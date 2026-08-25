package com.r3.ncr.api.model

import com.r3.ncr.api.model.enum.AssetType
import com.r3.ncr.cordapp.states.asset.AssetLocationVerificationStatus
import com.r3.ncr.cordapp.states.asset.AssetStatus
import com.r3.ncr.cordapp.states.asset.IBStatus
import org.hibernate.annotations.Where
import java.time.LocalDate
import java.time.LocalDateTime
import jakarta.persistence.*

@Entity
@Table(name = "assets")
data class Asset(

    @Id
    @Column(name = "id")
    val id: String? = null,

    @Column(name = "asset_type")
    @Enumerated(EnumType.STRING)
    val assetType: AssetType? = AssetType.ATM,

    @Column(name = "item_instance")
    val itemInstance: String?,

    @Column(name = "manufacturer")
    val manufacturer: String? = null,

    @Column(name = "country")
    val country: String? = null,

    @Column(name = "product_id")
    val productId: String?,

    @Column(name = "serial_nbr")
    val serialNbr: String?,

    @Column(name = "software_key_id")
    val softwareKeyId: String? = null,

    @Column(name = "owner")
    val owner: String? = null,

    @Column(name = "is_retired")
    val isretired: Boolean = false,

    @Column(name = "status")
    @Enumerated(EnumType.STRING)
    val status: AssetStatus? = null,

    @Column(name = "ib_status")
    @Enumerated(EnumType.STRING)
    val ibStatus: IBStatus = IBStatus.I,

    @Column(name = "at_destination")
    val atDestination: Boolean = false,

    @Column(name = "created_by")
    val createdBy: String,

    @Column(name = "updated_by")
    val updatedBy: String,

    @Column(name = "created_at")
    val createdAt: LocalDateTime,

    @Column(name = "updated_at")
    val updatedAt: LocalDateTime = LocalDateTime.now(),

    @Column(name = "is_active")
    val isactive: Boolean = true,

    @Column(name = "is_deleted")
    val isdeleted: Boolean = false,

    @ManyToOne
    @JoinColumn(name = "customer_id", referencedColumnName = "id", nullable = true)
    val customer: Customer?,

    @ManyToOne
    @JoinColumn(name = "site_id", referencedColumnName = "id", nullable = true)
    val site: Site? = null,

    @Column(name = "scan_latitude")
    val scanLatitude: String? = null,

    @Column(name = "scan_longitude")
    val scanLongitude: String? = null,

    @Column(name = "file_id")
    val fileId: String? = null,

    @Column(name = "ledger_id")
    val ledgerId: String? = null,

    @Deprecated("No longer in-use")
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

    @Column(name = "auto_updated")
    val autoUpdated: Boolean = false,

    @Column(name = "auto_moved")
    val autoMoved: Boolean = false,

    @Column(name = "new_location_scan")
    val newLocationScan: Boolean = false,

    @Column(name = "installed_address")
    val installedAddress: String? = null,

    @Column(name = "installed_ts")
    val installedTs: LocalDateTime? = null,

    @Column(name = "last_scan_ts")
    val lastScannedTimeStamp: LocalDate? = null,

    @Column(name = "asset_class")
    val assetClass: String? = null,

    @Column(name = "update_frozen")
    val updateFrozen: Boolean = false,

    @Column(name = "contract_updated")
    val contractUpdated: Boolean = false,

    @Column(name = "require_contract")
    val requireContract: Boolean = false,

    @Column(name = "scan_processed")
    val scanProcessed: Boolean = true,

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "suggested_site", referencedColumnName = "id", nullable = true)
    val suggestedSite: Site? = null,

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "prev_ib_site", referencedColumnName = "id", nullable = true)
    val prevIBSite: Site? = null,

    @Column(name = "current_location_scan_count")
    val currentLocationScanCount: Int = 0,

    @Column(name = "no_available_contract")
    var noAvailableContract: Boolean = false,

    @Column(name = "loc_verification_status")
    @Enumerated(EnumType.STRING)
    val locationVerificationStatus: AssetLocationVerificationStatus? = AssetLocationVerificationStatus.UnVerified,

    @Transient
    val suggestedServicesToAdd: List<String>? =null,

    @Transient
    val suggestedServicesToRemove: List<String>? =null,

    @OneToMany(cascade = [CascadeType.ALL], orphanRemoval = true, fetch = FetchType.EAGER)
    @JoinColumn(name = "ASSET_ID")
    @Where(clause = "is_active = 'true'")
    val suggestedEntitlements: MutableSet<SuggestedEntitlement> = mutableSetOf(),

    @Column(name = "source_field")
    val sourceField: String? = null

    ) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other == null || javaClass != other.javaClass) return false

        other as Asset

        if (assetType != other.assetType) return false
        if (productId != other.productId) return false
        return serialNbr == other.serialNbr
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
        return "Asset(id=$id, assetType=$assetType, itemInstance=$itemInstance, manufacturer='$manufacturer', country='$country', productId='$productId', serialNbr='$serialNbr', softwareKeyId=$softwareKeyId, owner=$owner, isretired=$isretired, status=$status, atDestination=$atDestination, createdBy=$createdBy, updatedBy=$updatedBy, createdAt=$createdAt, updatedAt=$updatedAt, isactive=$isactive, isdeleted=$isdeleted, noAvailableContract=$noAvailableContract, customer=$customer, suggestedServicesToAdd=$suggestedServicesToAdd,suggestedServicesToRemove=$suggestedServicesToRemove,suggestedEntitlements=$suggestedEntitlements)"
    }

}