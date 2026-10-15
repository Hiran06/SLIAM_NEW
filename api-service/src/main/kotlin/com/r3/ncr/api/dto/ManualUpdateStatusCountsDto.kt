package com.r3.ncr.api.dto

data class ManualUpdateStatusCountsDto(
    val Submitted: Long = 0,
    val Reviewing: Long = 0,
    val Processing: Long = 0,
    val Completed: Long = 0,
    val Canceled: Long = 0,
)
