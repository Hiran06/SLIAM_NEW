package com.r3.ncr.api.utils

object CSVBuilder {
    fun<T> convertToCSV(data: List<T>, columns: List<CSVColumn<T>>): String {
        val csvBuilder = StringBuilder()
        csvBuilder.append(columns.joinToString(",") {it.header}).append("\n")
        val rows = data.map { obj -> columns.joinToString(",") { column -> CsvUtils.escapeCsvField(column.extractor(obj)) } }
        csvBuilder.append(rows.joinToString("\n"))
        return csvBuilder.toString()
    }
}

data class CSVColumn<T>(val header: String, val extractor: (T) -> String)