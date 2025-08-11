package com.r3.ncr.api.dto

import com.r3.ncr.api.enums.ServiceTagUpdateRequestType

open class ServiceTagUpdateRequestDto (
    val newServiceTagValue: String,
    val assetId: String,
    val note: String?
)