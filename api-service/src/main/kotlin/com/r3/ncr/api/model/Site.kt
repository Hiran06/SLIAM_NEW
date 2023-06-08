package com.r3.ncr.api.model

import com.r3.ncr.api.model.enum.SiteStatus
import org.hibernate.annotations.GenericGenerator
import org.springframework.data.jpa.domain.AbstractAuditable_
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
    val ncrSiteId: String? = null,

    @ManyToOne
    @JoinColumn(name = "customer_id", referencedColumnName = "id", nullable = true)
    val customer: Customer? = null,

    @Column(name = "name")
    val name: String? = null,

    @Column(name = "original_corp")
    val originalCorp: String? = null,

    @Column(name = "branch_no")
    val branchNo: String? = null,

    @Column(name = "site_status")
    @Enumerated(EnumType.STRING)
    val siteStatus: SiteStatus? = null,

    @Column(name = "site_pulse")
    val sitePulse: Boolean? = null,

    @Column(name = "site_duns")
    val siteDuns: String? = null,

    @Column(name = "address_line1")
    val addressLine1: String? = null,

    @Column(name = "address_line2")
    val addressLine2: String? = null,

    @Column(name = "city")
    val city: String? = null,

    @Column(name = "state")
    val state: String? = null,

    @Column(name = "province")
    val province: String? = null,

    @Column(name = "postal_code")
    val postalCode: String? = null,

    @Column(name = "county")
    val county: String? = null,

    @Column(name = "country")
    val country: String? = null,

    @Column(name = "latitude")
    val latitude: String? = null,

    @Column(name = "longitude")
    val longitude: String? = null,

    @Column(name = "service_locationcode")
    val serviceLocationCode: String? = null,

    @Column(name = "site_usage")
    val siteUsage: String? = null,

    @Column(name = "channel_orgcode")
    val channelOrgCode: String? = null,

    @Column(name = "site_pref_lang")
    val sitePrefLang: String? = null,

    @Column(name = "created_by")
    val createdBy: String = "0",

    @Column(name = "updated_by")
    val updatedBy: String = "0",

    @Column(name = "created_at")
    val createdAt: LocalDateTime,

    @Column(name = "updated_at")
    val updatedAt: LocalDateTime = LocalDateTime.now(),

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

    constructor(id: String?, ncrSiteId: String?, name: String?, addressLine1: String?, addressLine2: String?, city: String?, state: String?, province: String?, postalCode: String?, country: String?, county: String?) : this(
        id = id,
        ncrSiteId = ncrSiteId,
        name = name,
        customer = null,
        siteStatus = SiteStatus.UnVerified,
        addressLine1 = addressLine1,
        addressLine2 = addressLine2,
        city = city,
        state = state,
        province = province,
        postalCode = postalCode,
        county = county,
        country = country,
        createdBy = "0",
        updatedBy = "0",
        createdAt = LocalDateTime.now(),
        updatedAt = LocalDateTime.now()
    )

    constructor(id: String?, ncrSiteId: String?, name: String?) : this(id, ncrSiteId, name, "", "", null, null, null, null, null, null)
    constructor(ncrSiteId: String?, name: String?): this(null, ncrSiteId, name)
    constructor(id: String?) : this(id, "","")

}