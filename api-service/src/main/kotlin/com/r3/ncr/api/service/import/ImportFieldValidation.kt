package com.r3.ncr.api.service.import

import com.r3.ncr.api.extensions.ValidationRule

enum class ImportFieldValidation(val mandatory: Boolean = false, val minLength: Int = -1, val maxLength: Int = -1, val rules: List<ValidationRule>? = null) {

    CustomerNbrValidation(minLength = 2, maxLength = 15, rules = listOf(ValidationRule.AlphaNum)),
    SiteNbrValidation(minLength = 3, maxLength = 15),
    ProductIdValidation(minLength = 5, maxLength = 15),
    SerialNbrValidation(minLength = 5, maxLength = 15),
    ItemInstanceNbrValidation(minLength = 5, maxLength = 15),
    ServiceNbrValidation(minLength = 5, maxLength = 15),
    ContractNbrValidation(minLength = 5, maxLength = 15),
    ContractModifierValidation(minLength = 5, maxLength = 15),
    LatitudeValidation(maxLength = 15, rules = listOf(ValidationRule.Latitude)),
    LongitudeValidation(maxLength = 15, rules = listOf(ValidationRule.Longitude)),
    ServiceCategoryValidation(maxLength = 10),
    ServiceDescriptionValidation(maxLength = 132),
    AccountSiteStatusCodeValidation(rules = listOf(ValidationRule.AccountSiteStatusCodeValidation))
}