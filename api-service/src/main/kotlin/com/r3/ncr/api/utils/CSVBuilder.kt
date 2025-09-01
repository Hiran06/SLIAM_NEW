package com.r3.ncr.api.utils

import java.io.BufferedWriter

object CSVBuilder {
    fun <T> convertToCSV(
        data: Sequence<T>, columns: List<CSVColumn<T>>, writer: BufferedWriter
    ) {

        // write headers
        writer.write(columns.joinToString(",") { CsvUtils.escapeCsvField(it.header) })
        writer.newLine()
        // write each row
        for (item in data) {
            val row = columns.joinToString(",") { CsvUtils.escapeCsvField(it.extractor(item)) }
            writer.write(row)
            writer.newLine()
        }

        writer.flush()
    }
}

data class CSVColumn<T>(val header: String, val extractor: (T) -> String)