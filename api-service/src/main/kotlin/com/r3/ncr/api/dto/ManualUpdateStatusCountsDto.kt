package com.r3.ncr.api.dto

data class ManualUpdateStatusCountsDto(
    val submitted: Long = 0,
    val reviewing: Long = 0,
    val processing: Long = 0,
    val completed: Long = 0,
    val canceled: Long = 0,
    val all: Long = 0,
)
