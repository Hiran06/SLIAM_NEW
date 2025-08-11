package com.r3.ncr.api.dto

open class SiteNameUpdateRequestDto (
    val newSiteNameValue: String,
    val assetId: String,
    val note: String?
)