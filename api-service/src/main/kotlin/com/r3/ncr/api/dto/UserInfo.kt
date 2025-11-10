package com.r3.ncr.api.dto

data class UserInfo(
    val name: String? = null,
    val roles: List<String>? = null,
    val emailId: String? = null,
    val mcns: List<String>? = null
) {
    fun isAdmin(): Boolean {
        return roles?.contains("ncr-admin")?:false
    }

    fun isNCRUser(): Boolean {
        return roles?.contains("ncr-user")?:false
    }
}

fun populateUserInfo(userInfoMap: Map<String, Any?>): UserInfo {
    return UserInfo(
        name = userInfoMap["name"] as String,
        roles = userInfoMap["roles"] as List<String>,
        emailId = userInfoMap["emailId"] as String,
        mcns = userInfoMap["mcns"] as List<String>,
    )
}