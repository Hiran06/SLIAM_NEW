package com.r3.ncr.api.utils

object CsvUtils {
    fun escapeCsvField(field: String?): String {
        if (field == null) return ""
        return if (field.contains(",") || field.contains("\"") || field.contains("\n")) {
            "\"" + field.replace("\"", "\"\"") + "\""
        } else {
            field
        }
    }
}