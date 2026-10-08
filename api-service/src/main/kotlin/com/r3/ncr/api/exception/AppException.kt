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

open class SystemBusyException(message: String? = null, cause: Throwable? = null) : Exception(message, cause)

open class ParameterValidationException(message: String? = null, cause: Throwable? = null) : Exception(message, cause)

open class ServiceTypeMissingException(
    val serviceType: String,
    val serviceNumber: String,
    message: String = "Service Type Entry missing for Service Type: $serviceType and Service Number: $serviceNumber",
    cause: Throwable? =null
): Exception(message, cause)

open class DuplicateCustomerMapException(
    val customerNbr: String,
    val assetClass: String,
    val productId: String,
    val serviceNumber: String,
    message: String = "Duplicate record exists for customer ${customerNbr}, " +
            "asset class ${assetClass}, " +
            "product ID ${productId}, " +
            "and service number $serviceNumber",
    cause: Throwable? = null
): Exception(message, cause)

open class CustomerMapNotFoundException(
    val id: String?,
    message: String = "Customer map not found for id: $id",
    cause: Throwable? = null
): Exception(message, cause)

open class McnAPIException(
    message: String = "",
    cause: Throwable? = null
): Exception(message, cause)

open class UnsupportedExportFileTypeException(
    message: String = "",
    cause: Throwable? = null
): Exception(message, cause)

open class ManualUpdateRequestException(
    message: String = "Manual Update Request failed",
    cause: Throwable? = null
): Exception(message, cause)