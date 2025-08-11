package com.r3.ncr.api.dto

import com.r3.ncr.api.enums.SiteNameUpdateRequestType

data class SiteNameValidateResponseDto(
    val siteNameUpdateRequestType: SiteNameUpdateRequestType,
    val message: String
)