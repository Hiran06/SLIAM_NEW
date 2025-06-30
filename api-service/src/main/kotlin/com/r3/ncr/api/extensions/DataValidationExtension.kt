package com.r3.ncr.api.extensions

import com.r3.ncr.api.extensions.ValidationRule.*
import org.apache.commons.lang3.time.DateUtils

data class StringValidity(
    val isValid: Boolean,
    val message: String
)

object ValidationConstant {
    const val Const_USING_OBJECT_CLASS = "Type 4-->Example of const using object class"
}

const val EmailRegEx = "[a-zA-Z0-9._-]+@[a-z]+.+[a-z]+"
const val NumberRegEx = "-?[0-9]+(\\.[0-9]+)?"
const val AlphaNumRegEx = "^[a-zA-Z0-9]*$"
const val AlphaRegEx = "^[a-zA-Z]*$"

enum class ValidationRule {
    Email,
    Digit,
    Number,
    AlphaNum,
    Date,
    Alpha,
    Datetime,
    Time,
    Latitude,
    Longitude,
    AccountSiteStatusCodeValidation
}

val dataTimeFormats = arrayOf(
    "yyyy-MM-dd HH:mm:ss",
    "yyyy-MM-dd",
    "yy/MM/dd",
    "dd-MMM-yyyy",
    "dd-MMM-yy"
)

fun String?.validate(
    fieldName: String,
    mandatory: Boolean = false,
    maxLen: Int = -1,
    minLen: Int = -1,
    valSet: List<String>? = null,
    regEx: Regex? = null,
    errorMsg: String? = null,
    rules: List<ValidationRule>? = null
): StringValidity {

    val message: StringBuilder by lazy {
        StringBuilder()
    }

    if (mandatory && this.isNullOrBlank()) {
        message.append("$fieldName field is mandatory.")
    }

    if ((maxLen > 0) && (!this.isNullOrBlank() && (this.length > maxLen))) {
        message.append("$fieldName field length(${this.length}) should be less than $maxLen.")
    }

    if ((minLen > 0) && (!this.isNullOrBlank() && (this.length < minLen))) {
        message.append("$fieldName field length(${this.length}) should be greater than $minLen.")
    }

    if (regEx != null && this != null && !regEx.matches(this)) {
        message.append("$fieldName - $errorMsg")
    }

    if(valSet != null && !valSet.contains(this)){
        message.append("$fieldName value should be from $valSet.")
    }

    if (!this.isNullOrBlank() && rules != null) rules.forEach { rule ->
        val dataVal = this
        when (rule) {
            Email -> if (!EmailRegEx.toRegex().matches(dataVal)) {
                message.append("$fieldName is not valid Email Address.")
            }

            Digit -> if (!dataVal.all { char -> char.isDigit() }) {
                message.append("$fieldName is not a digit.")
            }

            Number -> if (!NumberRegEx.toRegex().matches(dataVal)) {
                message.append("$fieldName is not a number.")
            }

            AlphaNum -> if (!AlphaNumRegEx.toRegex().matches(dataVal)) {
                message.append("$fieldName is not a alpha-numeric.")
            }

            Alpha -> if (!AlphaRegEx.toRegex().matches(dataVal)) {
                message.append("$fieldName is not alphabet.")
            }

            Datetime -> if (!dataVal.isValidDateTime(dataTimeFormats)) {
                message.append("$fieldName is not valid DateTime format.")
            }

            Date -> if (!dataVal.isValidDateTime(dataTimeFormats)) {
                message.append("$fieldName is not valid Date format.")
            }

            Time -> if (!dataVal.isValidDateTime(dataTimeFormats)) {
                message.append("$fieldName is not valid Time format.")
            }

            Latitude -> if (!NumberRegEx.toRegex().matches(dataVal) || !dataVal.toDouble().let{it >= -90 && it <= 90}) {
                message.append("$fieldName is not valid Latitude and value should be number between -90 to 90.")
            }

            Longitude -> if (!NumberRegEx.toRegex().matches(dataVal) || !dataVal.toDouble().let{it >= -180 && it <= 180}) {
                message.append("$fieldName is not valid Longitude and value should be number between -180 to 180.")
            }

            AccountSiteStatusCodeValidation -> if(!(dataVal.trim() == "A" || dataVal.trim() == "I" || dataVal.trim() == "U")){
                message.append("$fieldName is invalid. Valid values are A, I or U")
            }

        }
    }
    return StringValidity(isValid = message.toString().isBlank(), message = message.toString())
}


fun String.isValidDateTime(dateFormats: Array<String>): Boolean {
    return try {
        DateUtils.parseDate(this, *dateFormats)
        true
    } catch (e: Exception) {
        false
    }
}