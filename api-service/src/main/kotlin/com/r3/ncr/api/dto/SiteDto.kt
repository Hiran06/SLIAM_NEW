package com.r3.ncr.api.dto

import com.fasterxml.jackson.annotation.JsonInclude
import com.r3.ncr.api.model.Customer
import com.r3.ncr.api.model.Site
import com.r3.ncr.api.model.enum.SiteStatus
import java.time.LocalDateTime

@JsonInclude(JsonInclude.Include.NON_NULL)
data class SiteDto(

    val id: String? = null,
    val ncrSiteId: String,
    val customerId: String?,
    val name: String,
    val originalCorp: String,
    val branchNo: String,
    val siteStatus: SiteStatus,
    val sitePulse: String,
    val siteDuns: String,
    val addressLine1: String?,
    val addressLine2: String?,
    val city: String,
    val state: String,
    val province: String,
    val postalCode: String,
    val country: String,
    val geotag: String,
    val serviceLocationCode: String,
    val siteUsage: String?,
    val channelOrgCode: String?,
    val sitePrefLang: String?,
    val createdBy: String,
    val updatedBy: String,
    val createdAt: LocalDateTime?,
    val updatedAt: LocalDateTime?,
    val active: Boolean
){
    constructor(ncrSiteId: String, customerId: String, name: String) : this("", ncrSiteId, customerId, name, "", "", SiteStatus.Pending, "", "", "", "", "", "", "", "", "", "", "", "", "", "", "0", "0", LocalDateTime.now(), LocalDateTime.now(), true)
}

fun SiteDto.toModel(createdBy: String) = Site(
    id = id,
    ncrSiteId = ncrSiteId,
    customer = Customer(customerId),
    name = name,
    originalCorp = originalCorp,
    branchNo = branchNo,
    siteStatus = siteStatus,
    sitePulse = sitePulse,
    siteDuns = geotag,
    addressLine1 = addressLine1,
    addressLine2 = addressLine2,
    city = city,
    state = state,
    province = province,
    postalCode = postalCode,
    country = country,
    geotag = geotag,
    serviceLocationCode = serviceLocationCode,
    siteUsage = siteUsage,
    channelOrgCode = channelOrgCode,
    sitePrefLang = sitePrefLang,
    createdBy = createdBy,
    updatedBy = createdBy,
    createdAt = createdAt ?: LocalDateTime.now(),
    updatedAt = updatedAt ?: LocalDateTime.now(),
    isactive = active?: true,
    isdeleted = false

)

fun Site.toSiteDto(): SiteDto = SiteDto(id = id,
    ncrSiteId = ncrSiteId,
    customerId = customer?.id,
    name = name,
    originalCorp = originalCorp,
    branchNo = branchNo,
    siteStatus = siteStatus,
    sitePulse = sitePulse,
    siteDuns = geotag,
    addressLine1 = addressLine1,
    addressLine2 = addressLine2,
    city = city,
    state = state,
    province = province,
    postalCode = postalCode,
    country = country,
    geotag = geotag,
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