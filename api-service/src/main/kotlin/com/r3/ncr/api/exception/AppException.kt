package com.r3.ncr.api.exception


open class DataIntegrityException(message: String? = null, cause: Throwable? = null) : Exception(message, cause)

open class KeycloakUserCreationFailedException(code: Int, status: String?, message: String? = null, cause: Throwable? = null) : Exception(message, cause)