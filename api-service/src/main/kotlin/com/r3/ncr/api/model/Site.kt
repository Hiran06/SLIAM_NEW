package com.r3.ncr.api.model

import com.fasterxml.jackson.annotation.JsonBackReference
import com.r3.ncr.api.model.enum.SiteStatus
import org.hibernate.annotations.GenericGenerator
import java.time.LocalDateTime
import javax.persistence.*

@Entity
@Table(name = "sites")
data class Site(

    @Id
    @Column(name = "id")
    @GeneratedValue(generator = "system-uuid")
    @GenericGenerator(name = "system-uuid", strategy = "uuid2")
    val id: String? = null,

    @Column(name = "ncr_site_id")
    val ncrSiteId: String?,

    @ManyToOne
    @JoinColumn(name = "customer_id", referencedColumnName = "id", nullable = true)
    val customer: Customer?,

    @Column(name = "name")
    val name: String?,

    @Column(name = "original_corp")
    val originalCorp: String?,

    @Column(name = "branch_no")
    val branchNo: String?,

    @Column(name = "site_status")
    @Enumerated(EnumType.STRING)
    val siteStatus: SiteStatus?,

    @Column(name = "site_pulse")
    val sitePulse: Boolean?,

    @Column(name = "site_duns")
    val siteDuns: String?,

    @Column(name = "address_line1")
    val addressLine1: String?,

    @Column(name = "address_line2")
    val addressLine2: String?,

    @Column(name = "city")
    val city: String?,

    @Column(name = "state")
    val state: String?,

    @Column(name = "province")
    val province: String?,

    @Column(name = "postal_code")
    val postalCode: String?,

    @Column(name = "county")
    val county: String?,

    @Column(name = "country")
    val country: String?,

    @Column(name = "geotag")
    val geotag: String?,

    @Column(name = "service_locationcode")
    val serviceLocationCode: String?,

    @Column(name = "site_usage")
    val siteUsage: String?,

    @Column(name = "channel_orgcode")
    val channelOrgCode: String?,

    @Column(name = "site_pref_lang")
    val sitePrefLang: String?,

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
    val isdeleted: Boolean = false

) {
    constructor(ncrSiteId: String, name: String) : this(
        "",
        ncrSiteId,
        null,
        name,
        "",
        "",
        SiteStatus.Pending,
        false,
        "",
        "",
        "",
        "",
        "",
        "",
        "",
        "",
        "",
        "",
        "",
        "",
        "",
        "",
        "0",
        "0",
        LocalDateTime.now(),
        LocalDateTime.now()
    )

    constructor(ncrSiteId: String, addressLine1: String?, addressLine2: String?,city: String, state: String?, province: String?, postalCode: String?, country: String, county: String?, geotag: String?) : this(
        "",
        ncrSiteId,
        null,
        "",
        "",
        "",
        SiteStatus.Pending,
        false,
        "",
        addressLine1,
        addressLine2,
        city,
        state,
        province,
        postalCode,
        county,
        country,
        geotag,
        "",
        "",
        "",
        "",
        "0",
        "0",
        LocalDateTime.now(),
        LocalDateTime.now()
    )

    constructor(id: String?) : this(
        id,
        "",
        null,
        "",
        "",
        "",
        SiteStatus.Pending,
        false,
        "",
        "",
        "",
        "",
        "",
        "",
        "",
        "",
        "",
        "",
        "",
        "",
        "",
        "",
        "0",
        "0",
        LocalDateTime.now(),
        LocalDateTime.now()
    )

}