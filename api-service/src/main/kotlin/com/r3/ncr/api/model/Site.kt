package com.r3.ncr.api.model

import java.time.LocalDate
import java.time.LocalDateTime
import javax.persistence.*

@Entity
@Table(name = "sites")
data class Site(

    @Id
    @Column(name = "id")
    val id: String? = null,

    @Column(name = "ncr_siteId")
    val ncrSiteId: String,

    @Column(name = "customer_id")
    val customerId: String,

    @Column(name = "name")
    val name: String,

    @Column(name = "orginal_corp")
    val orginalCorp: String,

    @Column(name = "branch_no")
    val branchNo: String,

    @Column(name = "site_status")
    val siteStatus: String,

    @Column(name = "site_pulse")
    val sitePulse: String,

    @Column(name = "site_duns")
    val siteDuns: String,

    @Column(name = "address_line1")
    val addressLine1: String,

    @Column(name = "address_line2")
    val addressLine2: String,

    @Column(name = "city")
    val city: String,

    @Column(name = "state")
    val state: String,

    @Column(name = "province")
    val province: String,

    @Column(name = "country_name")
    val countryName: String,

    @Column(name = "postal_code")
    val postalCode: String,

    @Column(name = "country")
    val country: String,

    @Column(name = "geotag")
    val geotag: String,

    @Column(name = "service_locationcode")
    val serviceLocationcode: String,

    @Column(name = "site_usage")
    val siteUsage: String,

    @Column(name = "channel_orgcode")
    val channelOrgcode: String,

    @Column(name = "site_pref_lang")
    val sitePrefLang: String,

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

    /*@OneToOne(cascade = [CascadeType.PERSIST, CascadeType.MERGE], orphanRemoval = true)
    @JoinColumn(name = "investor_approval_id", referencedColumnName = "id")
    val approval: Approval? = null*/
) {
    //constructor(id: Int, customerNbr: String, name: String): this(id, customerNbr,  name,"", "", "", "", "", "", "","", LocalDate.now(),LocalDate.now())
}