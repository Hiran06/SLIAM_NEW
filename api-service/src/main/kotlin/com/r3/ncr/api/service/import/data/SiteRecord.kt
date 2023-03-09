package com.r3.ncr.api.service.import.data

import com.fasterxml.jackson.annotation.JsonInclude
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