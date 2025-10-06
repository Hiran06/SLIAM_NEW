package com.r3.ncr.api.dto

data class McnSourceResponse(
    val id: String?,
    val username: String?,
    val firstName: String?,
    val lastName: String?,
    val email: String?,
    val isInternal: Boolean?,
    val mcns: List<String>?,
    val isPartnerUser: Boolean?,
    val locale: String?,
    val isActive: Boolean?,
    val isFederatedUser: Boolean?,
    val entitlements: List<String>?
)