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

    @Column(name = "latitude")
    val latitude: String?,

    @Column(name = "longitude")
    val longitude: String?,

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
    val isdeleted: Boolean = false,

    @Column(name = "PREV_RESP_ID")
    val previousResponseId: String? = null,

    @Column(name = "place_id")
    val placeId: String? = null,

    @Column(name = "sugg_geotag")
    val suggestedGeotag: String? = null,

    @Column(name = "sugg_address")
    val suggestedAddress: String? = null

) {

    constructor(id: String?, ncrSiteId: String?, name: String?, addressLine1: String?, addressLine2: String?, city: String?, state: String?, province: String?, postalCode: String?, country: String?, county: String?, geotag: String?) : this(
        id,
        ncrSiteId,
        null,
        name,
        "",
        "",
        SiteStatus.UnVerified,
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

    constructor(id: String?, ncrSiteId: String?, name: String?) : this(id, ncrSiteId, name, "", "", null, null, null, null, null, null, null)
    constructor(ncrSiteId: String?, name: String?): this(null, ncrSiteId, name)
    constructor(id: String?) : this(id, "","")

}