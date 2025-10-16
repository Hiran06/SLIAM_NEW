package com.r3.ncr.api.model

import jakarta.persistence.*
import org.hibernate.annotations.GenericGenerator

@Entity
@Table(name = "customer_site_raw")
data class CustomerSiteRaw(
    @Id
    @Column(name = "id")
    @GeneratedValue(generator = "system-uuid")
    @GenericGenerator(name = "system-uuid", strategy = "uuid2")
    val id: String? = null,
    @Column(name = "site_nbr")
    val siteNbr: String? = null,

    @Column(name = "customer_nbr")
    val customerNbr: String? = null,

    @Column(name = "customer_name")
    val customerName: String? = null,

    @Column(name = "operating_unit")
    val operatingUnit: String? = null,

    @Column(name = "account_name")
    val accountName: String? = null
){
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other == null || javaClass != other.javaClass) return false

        other as CustomerSiteRaw

        return siteNbr == other.siteNbr
    }

    override fun hashCode(): Int {
        return siteNbr?.hashCode() ?: 0
    }
}