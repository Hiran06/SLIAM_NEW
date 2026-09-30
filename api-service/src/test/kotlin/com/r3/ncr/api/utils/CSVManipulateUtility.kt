package com.r3.ncr.api.utils

import org.apache.commons.csv.CSVFormat
import org.apache.commons.csv.CSVParser
import org.apache.commons.csv.CSVPrinter
import org.apache.commons.csv.CSVRecord
import java.io.FileReader
import java.io.FileWriter
import java.io.IOException
import java.io.Reader
import java.io.Writer
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import java.time.temporal.ChronoUnit

object CSVManipulateUtility {
    const val PATH: String = "C:\\Users\\pt350011\\Desktop\\DS2\\"
    const val GS_FILENAME: String = "7 SR Incremental Dataset 1.csv"
    const val CFS_FILENAME: String = "8 CFS Incremental Dataset 1.csv"

    @JvmStatic
    @Throws(IOException::class)
    fun main(args: Array<String>) {
        val dtf = DateTimeFormatter.ofPattern("dd MMM yyyy")
        val uploadDate = LocalDate.parse("21 May 2026", dtf)
        val days = ChronoUnit.DAYS.between(uploadDate, LocalDate.now())
        println("Days since upload: $days")

        manipulateGeoScanFile(PATH + GS_FILENAME, days)
        manipulateCFSFile(PATH + CFS_FILENAME, days)
    }

    @Throws(IOException::class)
    fun manipulateGeoScanFile(fileName: String, days: Long) {
        val formatter = DateTimeFormatter.ofPattern("d-MMM-yyyy")

        FileReader(fileName).use { reader: Reader ->
            CSVParser(reader, CSVFormat.DEFAULT).use { parser ->
                FileWriter(PATH + "GS_U.csv").use { writer: Writer ->
                    CSVPrinter(writer, CSVFormat.DEFAULT).use { printer ->
                        var header = true
                        for (record: CSVRecord in parser) {
                            val values = mutableListOf<String>()
                            record.forEach { values.add(it) }

                            if (!header) {
                                try {
                                    val date = LocalDate.parse(values[2], formatter)
                                    values[2] = date.plusDays(days).format(formatter)
                                } catch (_: DateTimeParseException) {
                                    // leave value untouched if it doesn't parse as a date
                                }
                            }
                            header = false
                            printer.printRecord(values)
                        }
                    }
                }
            }
        }
    }

    @Throws(IOException::class)
    fun manipulateCFSFile(fileName: String, days: Long) {
        val formatter = DateTimeFormatter.ofPattern("d-MMM-yyyy")

        FileReader(fileName).use { reader: Reader ->
            CSVParser(reader, CSVFormat.DEFAULT).use { parser ->
                FileWriter(PATH + "CFS_U.csv").use { writer: Writer ->
                    CSVPrinter(writer, CSVFormat.DEFAULT).use { printer ->
                        var header = true
                        for (record: CSVRecord in parser) {
                            val values = mutableListOf<String>()
                            record.forEach { values.add(it) }

                            if (!header && values.size > 131) {
                                println("${values[130]}, ${values[131]}")
                                try {
                                    val one = LocalDate.parse(values[130], formatter)
                                    val two = LocalDate.parse(values[131], formatter)
                                    values[130] = one.plusDays(days).format(formatter)
                                    values[131] = two.plusDays(days).format(formatter)
                                } catch (_: DateTimeParseException) {
                                    // leave values untouched if they don't parse as dates
                                }
                            }
                            header = false
                            printer.printRecord(values)
                        }
                    }
                }
            }
        }
    }
}
