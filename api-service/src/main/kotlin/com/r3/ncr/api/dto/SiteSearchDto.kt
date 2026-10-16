package com.r3.ncr.api.dto

import com.r3.ncr.api.model.Site

data class SiteSearchDto(
    val id: String?,
    val ncrSiteId: String?,
    val name: String?,
    val addressLine1: String?,
    val addressLine2: String?,
    val city: String?,
    val state: String?,
    val postalCode: String?,
    val country: String?
)

fun Site.toSiteSearchDto() = SiteSearchDto(
    id = id,
    ncrSiteId = ncrSiteId,
    name = name,
    addressLine1 = addressLine1,
    addressLine2 = addressLine2,
    city = city,
    state = state,
    postalCode = postalCode,
    country = country
)
