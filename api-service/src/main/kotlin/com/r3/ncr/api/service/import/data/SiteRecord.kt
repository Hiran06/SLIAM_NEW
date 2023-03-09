package com.r3.ncr.api.service.import.data

import com.fasterxml.jackson.annotation.JsonInclude
import com.r3.ncr.api.model.Asset
import com.r3.ncr.api.model.Contract
import com.r3.ncr.api.model.Customer
import com.r3.ncr.api.model.Site
import com.r3.ncr.api.model.enum.SiteStatus
import java.time.LocalDateTime

data class SiteRecord(

    val ncrSiteId: String?,
    val customerNbr: String?,
    val siteName: String?,
    val originalCorp: String?,
    val branchNo: String?,
    val siteStatus: SiteStatus?,
    val sitePulse: String?,
    val siteDuns: String?,
    val addressLine1: String?,
    val addressLine2: String?,
    val city: String?,
    val state: String?,
    val province: String?,
    val postalCode: String?,
    val county: String?,
    val country: String?,
    val geotag: String?,
    val serviceLocationCode: String?,
    val siteUsage: String?,
    val channelOrgCode: String?,
    val sitePrefLang: String?
)

fun SiteRecord.toModel(id: String, modifiedBy: String, customer: Customer?) = Site(
    id = id,
    ncrSiteId = ncrSiteId!!,
    customer = customer,
    name = siteName!!,
    originalCorp = originalCorp,
    branchNo = branchNo!!,
    siteStatus = siteStatus!!,
    sitePulse = sitePulse!!,
    siteDuns = siteDuns!!,
    addressLine1 = addressLine1,
    addressLine2 = addressLine2,
    city = city!!,
    state = state,
    province = province,
    postalCode = postalCode!!,
    county = county,
    country = country!!,
    geotag = geotag,
    serviceLocationCode = serviceLocationCode!!,
    siteUsage = siteUsage,
    channelOrgCode = channelOrgCode,
    sitePrefLang = sitePrefLang,
    createdBy = modifiedBy,
    updatedBy = modifiedBy,
    createdAt = LocalDateTime.now(),
    updatedAt = LocalDateTime.now(),
    isactive =  true,
    isdeleted = false
)

fun Site.toUpdatedModel(modifiedBy: String, siteRecord: SiteRecord, customer: Customer?) = Site(
    id = id,
    ncrSiteId = siteRecord.ncrSiteId!!,
    customer = customer,
    name = siteRecord.siteName,
    originalCorp = siteRecord.originalCorp,
    branchNo = siteRecord.branchNo!!,
    siteStatus = siteRecord.siteStatus!!,
    sitePulse = siteRecord.sitePulse!!,
    siteDuns = siteRecord.siteDuns!!,
    addressLine1 = siteRecord.addressLine1,
    addressLine2 = siteRecord.addressLine2,
    city = siteRecord.city!!,
    state = siteRecord.state,
    province = siteRecord.province,
    postalCode = siteRecord.postalCode!!,
    county = siteRecord.county,
    country = siteRecord.country!!,
    geotag = siteRecord.geotag,
    serviceLocationCode = siteRecord.serviceLocationCode!!,
    siteUsage = siteRecord.siteUsage,
    channelOrgCode = siteRecord.channelOrgCode,
    sitePrefLang = siteRecord.sitePrefLang,
    createdBy = modifiedBy,
    updatedBy = modifiedBy,
    createdAt = LocalDateTime.now(),
    updatedAt = LocalDateTime.now(),
    isactive =  true,
    isdeleted = false
)