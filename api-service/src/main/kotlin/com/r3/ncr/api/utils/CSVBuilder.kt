package com.r3.ncr.api.utils

import java.io.BufferedWriter

object CSVBuilder {
    fun <T> writeData(
        data: List<T?>, columns: List<CSVColumn<T>>, writer: BufferedWriter
    ) {
        // write each row
        for (item in data) {
            val row = columns.joinToString(",") { CsvUtils.escapeAndSanitizeCsvField(it.extractor(item)) }
            writer.write(row)
            writer.newLine()
        }

        writer.flush()
    }

    fun <T> writeHeaders(columns: List<CSVColumn<T>>, writer: BufferedWriter) {
        // write headers
        writer.write(columns.joinToString(",") { CsvUtils.escapeAndSanitizeCsvField(it.header) })
        writer.newLine()
    }

}

data class CSVColumn<T>(val header: String, val extractor: (T?) -> String)