package com.r3.ncr.api.dto

import com.fasterxml.jackson.annotation.JsonInclude
import com.r3.ncr.api.model.Site
import jdk.nashorn.internal.objects.NativeRegExp
import java.time.LocalDateTime

@JsonInclude(JsonInclude.Include.NON_NULL)
data class SiteDto(

    val id: String? = null,
    val ncrSiteId: String,
    val customer: String,
    val name: String,
    val orginalCorp: String,
    val branchNo: String,
    val siteStatus: String,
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
    val serviceLocationcode: String,
    val siteUsage: String?,
    val channelOrgcode: String?,
    val sitePrefLang: String?,
    val createdBy: String,
    val updatedBy: String,
    val createdAt: LocalDateTime?,
    val updatedAt: LocalDateTime?,
    val isactive: Boolean
){
    constructor(ncrSiteId: String, customer: String, name: String) : this("", ncrSiteId, customer, name, "", "", "", "", "", "", "", "", "", "", "", "", "", "", "", "", "", "0", "0", LocalDateTime.now(), LocalDateTime.now(), true)
}

fun SiteDto.toModel(createdBy: String) = Site(
    id = id,
    ncrSiteId = ncrSiteId,
    customer = customer,
    name = name,
    orginalCorp = orginalCorp,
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
    serviceLocationcode = serviceLocationcode,
    siteUsage = siteUsage,
    channelOrgcode = channelOrgcode,
    sitePrefLang = sitePrefLang,
    createdBy = createdBy,
    updatedBy = createdBy,
    createdAt = createdAt ?: LocalDateTime.now(),
    updatedAt = updatedAt ?: LocalDateTime.now(),
    isactive = isactive?: true,
    isdeleted = false

)

fun Site.toSiteDto(): SiteDto = SiteDto(id = id,
    ncrSiteId = ncrSiteId,
    customer = customer,
    name = name,
    orginalCorp = orginalCorp,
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
    serviceLocationcode = serviceLocationcode,
    siteUsage = siteUsage,
    channelOrgcode = channelOrgcode,
    sitePrefLang = sitePrefLang,
    createdBy = createdBy,
    updatedBy = createdBy,
    createdAt = createdAt,
    updatedAt = updatedAt,
    isactive = isactive
)