package com.r3.ncr.api.dto

import java.time.LocalDateTime

data class ErrorResponse(val code: Int, val message: String?, val timestamp: LocalDateTime?, val description: String?) {
    constructor(code: ErrorCodes, message: String?) : this(code.code, message, LocalDateTime.now(), "")
    constructor(code: ErrorCodes, message: String?, description: String?) : this(
        code.code,
        message,
        LocalDateTime.now(),
        description
    )
}

enum class ErrorCodes(val code: Int) {
    AUTHENTICATION_ERROR(1000), // Authentication error
    REFRESH_TOKEN_ERROR(1001), //  RefreshToken error

    UNEXPECTED_SERVER_ERROR(1100),
    INVALID_REQUEST_ERROR(1101),
    DUPLICATE_RECORD_ERROR(1102),
    RECORD_NOT_FOUND_ERROR(1102),

    FILE_UPLOAD_BAD_CONTENT_TYPE(2000),
    FILE_UPLOAD_BAD_FILE_TYPE(2001),
    FILE_UPLOAD_BAD_FILE_NAME(2002),
    FILE_DOWNLOAD_UNKNOWN_FILE(2003),
    FILE_DOES_NOT_EXIST(2004),
    FILE_LOCATION_NOT_FOUND(2005),
    SYSTEM_BUSY(2010),


    MCN_API_EXCEPTION(5001),

    APPROVER_CANNOT_BE_RESOURCE_CREATOR(3000),

    CUSTOMER_DOES_NOT_EXIST(5000),
    DUPLICATE_CUSTOMER(5001)


}