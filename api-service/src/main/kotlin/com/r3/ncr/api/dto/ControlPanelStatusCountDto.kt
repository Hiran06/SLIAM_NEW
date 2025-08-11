package com.r3.ncr.api.dto

import com.fasterxml.jackson.annotation.JsonInclude
import com.fasterxml.jackson.annotation.JsonInclude.Include

@JsonInclude(Include.NON_NULL)
data class ControlPanelStatusCountDto (
    val updateType: String,
    val counts: List<StatusCount>
    )

data class StatusCount(
    val status: String, // Store status name as a String
    val count: Long
)
