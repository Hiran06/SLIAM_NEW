package com.r3.manawan.api.controller

import com.r3.manawan.api.service.BIService
import com.r3.manawan.api.service.CsvFriendly
import com.r3.manawan.api.service.FindByType
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.PrintWriter
import java.time.LocalDate
import org.apache.commons.csv.CSVFormat
import org.apache.commons.csv.CSVPrinter
import org.springframework.context.annotation.Profile
import org.springframework.core.io.InputStreamResource
import org.springframework.http.HttpHeaders
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController

/**
 * BIController: allows admin download of on-ledger entities as CSV
 */
@RestController
@RequestMapping("/bi")
@Profile("corda")
class BIController(private var biService: BIService) {

    private val MAX_DATE = "2100-01-01"
    private val MIN_DATE = "2020-01-01"

    @GetMapping("/manawanTokens")
    fun getManawanTokens(@RequestParam findByType: FindByType, @RequestParam fromDate: String?, @RequestParam toDate: String?): ResponseEntity<Any> {
        val d1 = LocalDate.parse(fromDate?: MIN_DATE)
        val d2 = LocalDate.parse(toDate?: MAX_DATE)
        return buildResponse(
            biService.findManawanTokens(findByType, d1, d2),
            "manawan-tokens.csv"
        )
    }

    @GetMapping("/basisTokens")
    fun getBasisTokens(@RequestParam findByType: FindByType, @RequestParam fromDate: String?, @RequestParam toDate: String?): ResponseEntity<Any> {
        val d1 = LocalDate.parse(fromDate?: MIN_DATE)
        val d2 = LocalDate.parse(toDate?: MAX_DATE)
        return buildResponse(
            biService.findBasisTokens(findByType, d1, d2),
            "basis-tokens.csv"
        )
    }

    @GetMapping("/payments")
    fun getPayments(@RequestParam findByType: FindByType, @RequestParam fromDate: String?, @RequestParam toDate: String?): ResponseEntity<Any> {
        val d1 = LocalDate.parse(fromDate?: MIN_DATE)
        val d2 = LocalDate.parse(toDate?: MAX_DATE)
        return buildResponse(
            biService.findPayments(findByType, d1, d2),
            "payments.csv"
        )
    }

    private fun buildResponse(data: List<CsvFriendly>, filename: String): ResponseEntity<Any> {
        if (data.isEmpty())
            return ResponseEntity(
                HttpStatus.NOT_FOUND
            )

        val byteArrayOutputStream = ByteArrayOutputStream().use { out ->
            CSVPrinter(
                PrintWriter(out),  // withHeader is optional
                CSVFormat.DEFAULT
            ).use { csvPrinter ->
                csvPrinter.printRecord(data.first().getHeaderData())
                // populating the CSV content
                for (record in data) csvPrinter.printRecord(record.getFieldData())

                // writing the underlying stream
                csvPrinter.flush()
                ByteArrayInputStream(out.toByteArray())
            }
        }
        val fileInputStream = InputStreamResource(byteArrayOutputStream)
        // setting HTTP headers
        val headers = HttpHeaders()
        headers[HttpHeaders.CONTENT_DISPOSITION] = "attachment; filename=$filename"
        // defining the custom Content-Type
        headers[HttpHeaders.CONTENT_TYPE] = "text/csv"
        return ResponseEntity(
            fileInputStream,
            headers,
            HttpStatus.OK
        )
    }
}