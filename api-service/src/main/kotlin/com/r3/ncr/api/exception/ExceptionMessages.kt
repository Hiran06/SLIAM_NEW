package com.r3.ncr.api.exception

class ExceptionMessages {
    companion object{
        const val INTERNAL_ERROR = "Something went wrong. Please try again later."
        const val TRY_AGAIN = "Please try again after some time."
        const val ASSET_FETCH_FAILED = "Failed to fetch Asset(s)."
        const val ASSET_HISTORY_FETCH_FAILED = "Failed to fetch Asset History."
        const val AUTOMATION_RULE_FAILED = "Could not execute Automation Rule."
        const val CUSTOMER_MAP_FETCH_FAILED = "Failed to fetch Customer Map."
        const val CMAP_AUDIT_LOG_FETCH_FAILED = "Failed to fetch Customer Map Audit Log."
        const val AUTHENTICATION_ERROR = "Cannot authenticate user."
        const val DUPLICATE_RECORD = "Duplicate Record"
        const val RECORD_NOT_FOUND = "No Data Found"
        const val SERVICE_TYPE_MISSING = "Service Type Entry missing for Service Type: {0} and Service Number: {1}"
        const val DUPLICATE_CUSTOMER_MAP = "Duplicate record exists for customer: {0}, asset class: {1}, product ID: {2}, service number {3}"
        const val CUSTOMER_MAP_NOT_FOUND = "Customer map not found for id: {0}"
        const val FILE_LOCATION_NOT_FOUND = "File location not found"
        const val FILE__NOT_FOUND = "File not found"
        const val UPLOAD_IN_PROGRESS = "Upload/ Automation in Progress. Please wait for it to complete"
        const val EXTRACT_IN_PROGRESS = "Extract Generation in Progress. Please wait for it to complete"
        const val PARAMETER_VALIDATION_ERROR = "{0} "
    }
}

fun String.buildErrorMessage(params: List<String>): String{
    var msg = StringBuilder(this)
    params.forEachIndexed { index, param ->
        msg = StringBuilder(msg.replace(Regex("\\{$index\\}"), param))
    }
    return msg.toString()
}