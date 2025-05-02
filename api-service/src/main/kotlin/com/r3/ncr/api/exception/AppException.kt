package com.r3.ncr.api.exception


open class DataIntegrityException(message: String? = null, cause: Throwable? = null) : Exception(message, cause)

open class KeycloakUserCreationFailedException(
    code: Int, status: String?, message: String? = null, cause: Throwable? = null
) : Exception(message, cause)

open class UserAlreadyExistException(message: String? = null, cause: Throwable? = null) : Exception(message, cause)

open class CustomerNotFoundException(message: String? = null, cause: Throwable? = null) : Exception(message, cause)

open class AssetNotExistException(message: String? = null, cause: Throwable? = null) : Exception(message, cause)

open class ContractNotExistException(message: String? = null, cause: Throwable? = null) : Exception(message, cause)

open class SiteNotExistException(message: String? = null, cause: Throwable? = null) : Exception(message, cause)

open class InvalidUploadTypeException(message: String? = null, cause: Throwable? = null) : Exception(message, cause)

open class RecordValidationFailedException(message: String? = null, cause: Throwable? = null) : Exception(message, cause)

open class InvalidUserRoleException(message: String? = null, cause: Throwable? = null) : Exception(message, cause)

open class GeoTagMissingException(message: String? = null, cause: Throwable? = null) : Exception(message, cause)

open class DuplicateCFSLineException(message: String? = null, cause: Throwable? = null) : Exception(message, cause)