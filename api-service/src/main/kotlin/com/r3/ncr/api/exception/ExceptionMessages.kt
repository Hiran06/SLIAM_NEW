package com.r3.ncr.api.exception

class ExceptionMessages {
    companion object{
        const val INTERNAL_ERROR = "Something went wrong. Please try again later."
        const val TRY_AGAIN = "Please try again after some tome."
        const val ASSET_FETCH_FAILED = "Failed to fetch Asset(s)."
        const val ASSET_HISTORY_FETCH_FAILED = "Failed to fetch Asset History."
        const val AUTOMATION_RULE_FAILED = "Could not execute Automation Rule."
        const val CUSTOMER_MAP_FETCH_FAILED = "Failed to fetch Customer Map."
    }
}