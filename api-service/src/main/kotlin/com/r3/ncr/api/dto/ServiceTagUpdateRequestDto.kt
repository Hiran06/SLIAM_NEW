package com.r3.ncr.api.dto

open class ServiceTagUpdateRequestDto (
    val newServiceTagValue: String,
    val assetId: String,
    val note: String?
)