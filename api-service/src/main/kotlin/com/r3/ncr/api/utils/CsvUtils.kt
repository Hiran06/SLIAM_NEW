package com.r3.ncr.api.utils

object CsvUtils {
    fun escapeAndSanitizeCsvField(field: String?): String {
        if (field.isNullOrEmpty()) {
            return ""
        }
        var sanitizedField = field
        if (sanitizedField.startsWith("=") ||
            sanitizedField.startsWith("+") ||
            sanitizedField.startsWith("-") ||
            sanitizedField.startsWith("@")) {
            sanitizedField = "'$sanitizedField"
        }
        if (sanitizedField.contains(",") || sanitizedField.contains("\"") || sanitizedField.contains("\n")) {
            // Escape double quotes by doubling them
            sanitizedField = "\"" + sanitizedField.replace("\"", "\"\"") + "\""

        }
        return sanitizedField
    }
}