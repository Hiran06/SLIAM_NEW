package com.r3.ncr.api.utils

import java.io.File
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException

fun main1(args: Array<String>) {
    println(LocalDate.now().minusDays(126)) // April 02
}

const val PATH = "/Users/ashutosh.meher/Desktop/NCR/WellsData/"
//"/Users/ashutosh.meher/Desktop/NCR/UAT-Files/"
const val GS_FILENAME = "GS.csv"
const val CFS_FILENAME = "CFS.csv"

fun main2(args: Array<String>) {
    val days = 126L

    manipulateGeoScanFile("${PATH}${GS_FILENAME}", days)
    manipulateCFSFile("${PATH}${CFS_FILENAME}", days)
}

fun manipulateGeoScanFile (fileName: String, days: Long) {
    var headerTokens: List<String> = emptyList()
    var line: Int = 0
    val matchCommaNotInQuotes = Regex("""\,(?=([^"]*"[^"]*")*[^"]*$)""")
    val newLines = mutableListOf<String>()
    File(fileName)
        .forEachLine {
            ++line
            val tokens = it.split(matchCommaNotInQuotes)
            if (line == 1) {
                newLines.add(it)
            } else {
//                    println("${tokens[2]}")
                val formatter = DateTimeFormatter.ofPattern("d-MMM-yy")
                val j = LocalDate.parse(tokens[2], formatter)
                val x = j.plusDays(days).format(formatter)
                val uLine = it.replace(tokens[2].toRegex(), x)
//                println(it)
                newLines.add(uLine)
            }
        }
    File("${PATH}GS_U.csv").printWriter().use { out ->
        newLines.forEach {
            out.println(it)
        }
    }
}

fun manipulateCFSFile (fileName: String, days: Long) {
    var headerTokens: List<String> = emptyList()
    var line: Int = 0
    val matchCommaNotInQuotes = Regex("""\,(?=([^"]*"[^"]*")*[^"]*$)""")
    val newLines = mutableListOf<String>()
    File(fileName)
        .forEachLine {
            ++line
            val tokens = it.split(matchCommaNotInQuotes)
            if (line == 1) {
                newLines.add(it)
            } else {
                println("${tokens[130]}, ${tokens[131]}")
                try {
                    val formatter = DateTimeFormatter.ofPattern("d-MMM-yy")
                    val one = LocalDate.parse(tokens[130], formatter)
                    val two = LocalDate.parse(tokens[131], formatter)
                    val oneU = one.plusDays(days).format(formatter)
                    val twoU = two.plusDays(days).format(formatter)
                    val orig = "${tokens[130]},${tokens[131]}"
                    val newVal = "$oneU,$twoU"
                    val uLine = it.replace(orig, newVal)
                    println(orig)
                    println(newVal)
                    println(it)
                    println(uLine)
                    newLines.add(uLine)
                }catch (e: DateTimeParseException) {
                    val orig = "${tokens[130]},${tokens[131]}"
                    newLines.add(orig)
                }

            }
        }
    File("${PATH}CFS_U.csv").printWriter().use { out ->
        newLines.forEach {
            out.println(it)
        }
    }
}