package com.r3.ncr.api.dto

import com.fasterxml.jackson.annotation.JsonInclude
import com.r3.ncr.api.model.Customer
import com.r3.ncr.api.model.Site
import com.r3.ncr.api.model.enum.SiteStatus
import java.time.LocalDateTime
import javax.persistence.Column

@JsonInclude(JsonInclude.Include.NON_NULL)
data class SiteDto(

    val id: String? = null,
    val ncrSiteId: String? = null,
    val customer: CustomerDto? = null,
    val name: String? = null,
    val originalCorp: String? = null,
    val branchNo: String? = null,
    val siteStatus: SiteStatus? = null,
    val sitePulse: Boolean? = null,
    val siteDuns: String? = null,
    val addressLine1: String? = null,
    val addressLine2: String? = null,
    val city: String? = null,
    val state: String? = null,
    val province: String? = null,
    val postalCode: String? = null,
    val county: String? = null,
    val country: String? = null,
    val geotag: List<String>? = null,
    val serviceLocationCode: String? = null,
    val siteUsage: String? = null,
    val channelOrgCode: String? = null,
    val sitePrefLang: String? = null,
    val createdBy: String? = null,
    val updatedBy: String? = null,
    val createdAt: LocalDateTime? = null,
    val updatedAt: LocalDateTime? = null,
    val active: Boolean? = true,

    val previousResponseId: String? = null,
    val placeId: String? = null,
    val suggestedGeotag: List<String>? = null,
    val suggestedAddress: String? = null

) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (javaClass != other?.javaClass) return false

        other as SiteDto

        if (id != other.id) return false
        if (ncrSiteId != other.ncrSiteId) return false
        if (customer != other.customer) return false
        if (name != other.name) return false
        if (createdBy != other.createdBy) return false
        if (updatedBy != other.updatedBy) return false
        if (createdAt != other.createdAt) return false
        if (updatedAt != other.updatedAt) return false
        return true
    }

    override fun hashCode(): Int {
        var result = id?.hashCode() ?: 0
        result = 31 * result + (ncrSiteId?.hashCode() ?: 0)
        result = 31 * result + (customer?.hashCode() ?: 0)
        result = 31 * result + (name?.hashCode() ?: 0)
        result = 31 * result + (createdBy?.hashCode() ?: 0)
        result = 31 * result + (updatedBy?.hashCode() ?: 0)
        result = 31 * result + (createdAt?.hashCode() ?: 0)
        result = 31 * result + (updatedAt?.hashCode() ?: 0)
        return result
    }
}

fun SiteDto.toModel(createdBy: String, customerId: String) = Site(
    id = id,
    ncrSiteId = ncrSiteId,
    customer = Customer(customerId),
    name = name,
    originalCorp = originalCorp,
    branchNo = branchNo,
    siteStatus = siteStatus,
    sitePulse = sitePulse,
    siteDuns = siteDuns,
    addressLine1 = addressLine1,
    addressLine2 = addressLine2,
    city = city,
    state = state,
    province = province,
    postalCode = postalCode,
    county = county,
    country = country,
    latitude = if(geotag != null && geotag.size > 1) geotag[0] else null,
    longitude = if(geotag != null && geotag.size > 1) geotag[1] else null,
    suggestedGeotag = suggestedGeotag?.joinToString(","),
    placeId = placeId,
    serviceLocationCode = serviceLocationCode,
    siteUsage = siteUsage,
    channelOrgCode = channelOrgCode,
    sitePrefLang = sitePrefLang,
    createdBy = createdBy,
    updatedBy = createdBy,
    createdAt = createdAt ?: LocalDateTime.now(),
    updatedAt = updatedAt ?: LocalDateTime.now(),
    isactive = active ?: true,
    isdeleted = false

)

fun Site.toSiteDto(): SiteDto = SiteDto(
    id = id,
    ncrSiteId = ncrSiteId,
    customer = if(customer != null) CustomerDto(id = customer.id, customerNbr = customer.customerNbr, customerName = customer.customerName) else null,
    name = name,
    originalCorp = originalCorp,
    branchNo = branchNo,
    siteStatus = siteStatus,
    sitePulse = sitePulse,
    siteDuns = siteDuns,
    addressLine1 = addressLine1,
    addressLine2 = addressLine2,
    city = city,
    state = state,
    province = province,
    postalCode = postalCode,
    country = country,
    county = county,
    geotag = if(latitude != null && longitude != null) listOf(latitude, longitude) else null,
    suggestedGeotag = suggestedGeotag?.split(","),
    placeId = placeId,
    serviceLocationCode = serviceLocationCode,
    siteUsage = siteUsage,
    channelOrgCode = channelOrgCode,
    sitePrefLang = sitePrefLang,
    createdBy = createdBy,
    updatedBy = createdBy,
    createdAt = createdAt,
    updatedAt = updatedAt,
    active = isactive
)