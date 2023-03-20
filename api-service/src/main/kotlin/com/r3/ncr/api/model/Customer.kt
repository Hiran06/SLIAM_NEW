package com.r3.ncr.api.model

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
    val isdeleted: Boolean = false

    /*@OneToMany(cascade = [CascadeType.ALL], orphanRemoval = true, fetch = FetchType.LAZY, mappedBy = "customer")
    val assets: Set<Asset>? = emptySet(),

    @OneToMany(cascade = [CascadeType.ALL], orphanRemoval = true, fetch = FetchType.LAZY, mappedBy = "customer")
    val contracts: Set<Contract>? = emptySet(),

    @OneToMany(cascade = [CascadeType.ALL], orphanRemoval = true, fetch = FetchType.LAZY, mappedBy = "customer")
    val sites: Set<Site>? = emptySet()*/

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

    constructor(id: String?) : this(id, "","")
}