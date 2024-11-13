package com.r3.ncr.api.model

import java.time.LocalDateTime
import javax.persistence.*

@Entity
@Table(name = "asset_services_raw")
data class AssetServicesRaw(

    @Id
    @Column(name = "id")
    val id: String? = null,

    @Column(name = "item_instance")
    val itemInstance: String?,

    @Column(name = "contract_nbr")
    val contractNbr: String? = null,

    @Column(name = "contract_modifier")
    val contractModifier: String? = null,

    @Column(name = "service_line_number")
    val serviceLineNbr: String? = null,

    @Column(name = "service_nbr")
    val serviceNbr: String?,

    @Column(name = "ncr_site_id")
    val ncrSiteId: String? = null,

    @Column(name = "subline_nbr")
    val sublineNbr: String?,

    @Column(name = "product_id")
    val productId: String?,

    @Column(name = "serial_nbr")
    val serialNbr: String?,

    @Column(name = "country")
    val country: String? = null,

    @Column(name = "customer_nbr")
    val customerNbr: String? = null,

    @Column(name = "created_at")
    val createdAt: LocalDateTime,

    @Column(name = "updated_at")
    val updatedAt: LocalDateTime = LocalDateTime.now(),

    @Column(name = "quote_nbr")
     var quoteNbr: String?
    ) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (javaClass != other?.javaClass) return false

        other as AssetServicesRaw

        return (itemInstance == other.itemInstance && serviceNbr == other.serviceNbr)
    }

    override fun hashCode(): Int {
        var result = itemInstance?.hashCode() ?: 0
        result = 31 * result + (serviceNbr?.hashCode() ?: 0)
        result = 31 * result + (serialNbr?.hashCode() ?: 0)
        result = 31 * result + (contractNbr?.hashCode() ?: 0)
        return result
    }

    override fun toString(): String {
        return "AssetServicesRaw(id=$id, itemInstance=$itemInstance, country='$country', productId='$productId', serialNbr='$serialNbr', createdAt=$createdAt, updatedAt=$updatedAt)"
    }

}