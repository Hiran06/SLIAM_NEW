package com.r3.manawan.api.controller

data class ErrorResponse(val code: Int, val message: String?) {
    constructor(code: ErrorCodes, message: String?) : this(code.code, message)
}

enum class ErrorCodes(val code: Int) {
    AUTHENTICATION_ERROR(1000), // Authentication error
    REFRESH_TOKEN_ERROR(1001), //  RefreshToken error

    UNEXPECTED_SERVER_ERROR(1100),

    FILE_UPLOAD_BAD_CONTENT_TYPE(2000),
    FILE_UPLOAD_BAD_FILE_TYPE(2001),
    FILE_UPLOAD_BAD_FILE_NAME(2002),

    FILE_DOWNLOAD_UNKNOWN_FILE(2003),

    APPROVER_CANNOT_BE_RESOURCE_CREATOR(3000),

    manawan_TOKEN_NOT_FOUND(4000),
    manawan_TOKEN_ALREADY_APPROVED(4001),
    manawan_TOKEN_RATING_IS_THE_SAME(4003),

    INVESTOR_DOES_NOT_EXIST(5000),
    DUPLICATE_INVESTOR(5001),

    DUPLICATE_PAYMENT(6000)
}