package com.r3.ncr.api.dto.offledger

import com.fasterxml.jackson.annotation.JsonIgnoreProperties
import com.fasterxml.jackson.annotation.JsonInclude

@JsonInclude(JsonInclude.Include.NON_NULL)
@JsonIgnoreProperties(ignoreUnknown = true)
data class ValidateAddressResponse(
    val result: ValidationResult?,
    val responseId: String?
)

@JsonIgnoreProperties(ignoreUnknown = true)
data class ValidationResult(
    val verdict: Verdict?,
    val address: AddressResponse?,
    val geocode: GeoCode?
)

@JsonIgnoreProperties(ignoreUnknown = true)
data class Verdict(

    val regionCode: String?,
    val inputGranularity: String?,
    val validationGranularity: String?,
    val geocodeGranularity: String?,
    val addressComplete: Boolean?,
    val hasUnconfirmedComponents: Boolean?,
    val hasInferredComponents: Boolean?,
    val hasReplacedComponents: Boolean?

)

@JsonIgnoreProperties(ignoreUnknown = true)
data class AddressResponse(

    val formattedAddress: String?,
    val postalAddress: PostalAddress?,
    val addressComponents: List<AddressComponent>?,
    val missingComponentTypes: List<String>?,
    val unconfirmedComponentTypes: List<String>?,
    val unresolvedTokens: List<String>?

)

@JsonIgnoreProperties(ignoreUnknown = true)
data class GeoCode(
    val location: LatLng?,
    val placeId: String?
)

@JsonIgnoreProperties(ignoreUnknown = true)
data class AddressComponent(
    val componentName: ComponentName?,
    val componentType: String?,
    val confirmationLevel: String?,
    val inferred: Boolean?,
    val spellCorrected: Boolean?,
    val replaced: Boolean?,
    val unexpected: Boolean?
)

@JsonIgnoreProperties(ignoreUnknown = true)
data class ComponentName(
    val text: String?,
    val languageCode: String?
)

@JsonIgnoreProperties(ignoreUnknown = true)
data class PostalAddress(
    val postalCode: String?,
    val administrativeArea: String?,
    val locality: String?,
    val sublocality: String?,
    val addressLines: List<String>?
)

@JsonIgnoreProperties(ignoreUnknown = true)
data class LatLng(
    val latitude: String?,
    val longitude: String?
)