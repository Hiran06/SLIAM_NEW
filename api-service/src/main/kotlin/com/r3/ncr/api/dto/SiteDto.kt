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
    val ncrSiteId: String?,
    val customer: CustomerDto?,
    val name: String?,
    val originalCorp: String?,
    val branchNo: String?,
    val siteStatus: SiteStatus? = null,
    val sitePulse: Boolean?,
    val siteDuns: String?,
    val addressLine1: String?,
    val addressLine2: String?,
    val city: String?,
    val state: String?,
    val province: String?,
    val postalCode: String?,
    val county: String?,
    val country: String?,
    val geotag: List<String>?,
    val serviceLocationCode: String?,
    val siteUsage: String?,
    val channelOrgCode: String?,
    val sitePrefLang: String?,
    val createdBy: String?,
    val updatedBy: String?,
    val createdAt: LocalDateTime?,
    val updatedAt: LocalDateTime?,
    val active: Boolean? = true,

    val previousResponseId: String? = null,
    val placeId: String? = null,
    val suggestedGeotag: List<String>? = null,
    val suggestedAddress: String? = null

) {
    constructor(id: String? = null, ncrSiteId: String, customerId: String, name: String) : this(
        id,
        ncrSiteId,
        CustomerDto(customerId),
        name,
        "",
        "",
        SiteStatus.UnVerified,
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
        null,
        "",
        "",
        "",
        "0",
        "0",
        "0",
        LocalDateTime.now(),
        LocalDateTime.now(),
        true
    )

    constructor(id: String?) : this(id, "", "", "")

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (javaClass != other?.javaClass) return false

        other as SiteDto

        if (id != other.id) return false
        if (ncrSiteId != other.ncrSiteId) return false
        if (customer != other.customer) return false
        if (name != other.name) return false
        if (originalCorp != other.originalCorp) return false
        if (branchNo != other.branchNo) return false
        if (siteStatus != other.siteStatus) return false
        if (sitePulse != other.sitePulse) return false
        if (siteDuns != other.siteDuns) return false
        if (addressLine1 != other.addressLine1) return false
        if (addressLine2 != other.addressLine2) return false
        if (city != other.city) return false
        if (state != other.state) return false
        if (province != other.province) return false
        if (postalCode != other.postalCode) return false
        if (county != other.county) return false
        if (country != other.country) return false
        if (serviceLocationCode != other.serviceLocationCode) return false
        if (siteUsage != other.siteUsage) return false
        if (channelOrgCode != other.channelOrgCode) return false
        if (sitePrefLang != other.sitePrefLang) return false
        if (createdBy != other.createdBy) return false
        if (updatedBy != other.updatedBy) return false
        if (createdAt != other.createdAt) return false
        if (updatedAt != other.updatedAt) return false
        if (active != other.active) return false

        return true
    }

    override fun hashCode(): Int {
        var result = id?.hashCode() ?: 0
        result = 31 * result + (ncrSiteId?.hashCode() ?: 0)
        result = 31 * result + (customer?.hashCode() ?: 0)
        result = 31 * result + (name?.hashCode() ?: 0)
        result = 31 * result + (originalCorp?.hashCode() ?: 0)
        result = 31 * result + (branchNo?.hashCode() ?: 0)
        result = 31 * result + (siteStatus?.hashCode() ?: 0)
        result = 31 * result + (sitePulse?.hashCode() ?: 0)
        result = 31 * result + (siteDuns?.hashCode() ?: 0)
        result = 31 * result + (addressLine1?.hashCode() ?: 0)
        result = 31 * result + (addressLine2?.hashCode() ?: 0)
        result = 31 * result + (city?.hashCode() ?: 0)
        result = 31 * result + (state?.hashCode() ?: 0)
        result = 31 * result + (province?.hashCode() ?: 0)
        result = 31 * result + (postalCode?.hashCode() ?: 0)
        result = 31 * result + (county?.hashCode() ?: 0)
        result = 31 * result + (country?.hashCode() ?: 0)
        result = 31 * result + (serviceLocationCode?.hashCode() ?: 0)
        result = 31 * result + (siteUsage?.hashCode() ?: 0)
        result = 31 * result + (channelOrgCode?.hashCode() ?: 0)
        result = 31 * result + (sitePrefLang?.hashCode() ?: 0)
        result = 31 * result + (createdBy?.hashCode() ?: 0)
        result = 31 * result + (updatedBy?.hashCode() ?: 0)
        result = 31 * result + (createdAt?.hashCode() ?: 0)
        result = 31 * result + (updatedAt?.hashCode() ?: 0)
        result = 31 * result + (active?.hashCode() ?: 0)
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
    customer = CustomerDto(customer?.id, customer?.customerNbr, customer?.customerName, null, null, null),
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