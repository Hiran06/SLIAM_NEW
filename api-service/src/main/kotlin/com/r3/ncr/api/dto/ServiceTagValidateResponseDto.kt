package com.r3.ncr.api.dto

import com.r3.ncr.api.enums.ServiceTagUpdateRequestType

data class ServiceTagValidateResponseDto(
    val serviceTagUpdateRequestType: ServiceTagUpdateRequestType,
    val message: String
)