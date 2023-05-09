package com.r3.ncr.api.model

import com.fasterxml.jackson.annotation.JsonManagedReference
import org.hibernate.annotations.GenericGenerator
import java.time.LocalDateTime
import javax.persistence.*

@Entity
@Table(name = "customers")
data class Customer(

    @Id
    @Column(name = "id")
    @GeneratedValue(generator = "system-uuid")
    @GenericGenerator(name = "system-uuid", strategy = "uuid2")
    val id: String? = null,

    @Column(name = "customer_nbr")
    val customerNbr: String,

    @Column(name = "customer_name")
    val customerName: String,

    @Column(name = "contact_person")
    val contactPerson: String?,

    @Column(name = "primary_email")
    val primaryEmail: String?,

    @Column(name = "primary_phone")
    val primaryPhone: String?,

    @Column(name = "hq_addressline1")
    val hqAddressline1: String?,

    @Column(name = "hq_addressline2")
    val hqAddressline2: String?,

    @Column(name = "hq_state")
    val hqState: String?,

    @Column(name = "hq_city")
    val hqCity: String?,

    @Column(name = "hq_province")
    val hqProvince: String?,

    @Column(name = "hq_postalcode")
    val hqPostalcode: String?,

    @Column(name = "hq_county")
    val hqCounty: String?,

    @Column(name = "hq_country")
    val hqCountry: String?,

    @Column(name = "created_by")
    val createdBy: String,

    @Column(name = "updated_by")
    val updatedBy: String,

    @Column(name = "created_at")
    val createdAt: LocalDateTime?,

    @Column(name = "updated_at")
    val updatedAt: LocalDateTime?,

    @Column(name = "is_active")
    val isactive: Boolean = true,

    @Column(name = "is_deleted")
    val isdeleted: Boolean = false,

    @Column(name = "operating_unit")
    val operatingUnit: String? = null,

    @Column(name = "account_name")
    val accountName: String? = null,

    @Column(name = "ncr_industry")
    val ncrIndustry: String? = null,

    @OneToMany(
        targetEntity = Asset::class,
        mappedBy = "customer",
        fetch = FetchType.LAZY,
        cascade = [CascadeType.PERSIST, CascadeType.MERGE],
        orphanRemoval = true
    )
    var assets: MutableSet<Asset> = mutableSetOf(),

    @OneToMany(
        targetEntity = Contract::class,
        mappedBy = "customer",
        fetch = FetchType.LAZY,
        cascade = [CascadeType.PERSIST, CascadeType.MERGE],
        orphanRemoval = true
    )
    var contracts: MutableSet<Contract> = mutableSetOf(),

    @OneToMany(
        targetEntity = Site::class,
        mappedBy = "customer",
        fetch = FetchType.LAZY,
        cascade = [CascadeType.PERSIST, CascadeType.MERGE],
        orphanRemoval = true
    )
    var sites: MutableSet<Site> = mutableSetOf()

) {
    constructor(id: String?, customerNbr: String, customerName: String) : this(
        id,
        customerNbr,
        customerName,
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
        LocalDateTime.now(),
        LocalDateTime.now(),
        true,
        false
    )

    constructor(customerNbr: String, customerName: String) : this("", customerNbr, customerName)

    constructor(id: String) : this(id, "","")

    override fun toString(): String {
        return "Customer(id=$id, customerNbr='$customerNbr', customerName='$customerName', contactPerson=$contactPerson, primaryEmail=$primaryEmail, primaryPhone=$primaryPhone, hqAddressline1=$hqAddressline1, hqAddressline2=$hqAddressline2, hqState=$hqState, hqCity=$hqCity, hqProvince=$hqProvince, hqPostalcode=$hqPostalcode, hqCounty=$hqCounty, hqCountry=$hqCountry, createdBy='$createdBy', updatedBy='$updatedBy', createdAt=$createdAt, updatedAt=$updatedAt, isactive=$isactive, isdeleted=$isdeleted)"
    }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (javaClass != other?.javaClass) return false

        other as Customer

        if (customerNbr != other.customerNbr) return false

        return true
    }

    override fun hashCode(): Int {
        return customerNbr.hashCode()
    }

}