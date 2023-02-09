package com.r3.manawan.api.service

import com.github.doyaaaaaken.kotlincsv.dsl.csvReader
import com.github.doyaaaaaken.kotlincsv.dsl.csvWriter
import com.r3.manawan.api.model.BasisToken
import com.r3.manawan.api.model.FileStorage
import com.r3.manawan.api.model.MonthlyReport
import com.r3.manawan.api.model.enum.PaymentMethod
import com.r3.manawan.api.model.enum.Status
import com.r3.manawan.api.repository.BasisTokenRepository
import com.r3.manawan.api.repository.MonthlyUpdateRepository
import java.io.File
import java.math.BigDecimal
import java.time.LocalDate
import java.time.format.DateTimeFormatterBuilder

class OffLedgerService(
    private val basisTokenRepository: BasisTokenRepository,
    private val monthlyReportRepository : MonthlyUpdateRepository
) {

    fun monthlyTokenUpdateReport(file: String, fileStorage: FileStorage, originatorId: String) {
        val rows = csvReader().readAllWithHeader(File(file))
        for (row in rows) {
            val monthlyReport = MonthlyReport(
                null,
                originatorId = originatorId,
                contractNumber = row["S005"]!!.toInt(),
                parentCompanyId = row["KBKONZNR"]!!,
                parentCompany = row["KBKONZ"]!!,
                ajWithoutTaxes = row["S570netto"].toString(),
                earlyTermination = row["vorzeitig_beendet"]!!.toBool(),
                delayInPaymentDays = row["term of payment"]!!.toInt(),
                default = row["default"]!!.toBool(),
                payedPrevious = row["payed_previous"]!!.toBigDecimal(),
                payableRate = row["Payable"]!!.toBigDecimal(),
                fileStorage = fileStorage
            )
            monthlyReportRepository.save(monthlyReport)
        }
    }

    fun updateFileWithLedgerId(file: String) {
        val rows = csvReader().readAllWithHeader(File(file))
        var myRow: MutableMap<String, String>
        csvWriter().open(file) {
            val headers = rows[0].keys.toList()
            writeRow(headers)
            for (row in rows) {
                myRow = row.toMutableMap()
                val repoRow = basisTokenRepository.findById(myRow["Off Ledger ID"]!!).get()
                myRow["Status"] = repoRow.status.toString()
                myRow["Ledger ID"] = repoRow.ledgerId.toString()
                val toWrite = myRow.values.toList()
                writeRow(toWrite)
            }
        }
    }

    fun saveTokensFromFile(file: String, fileStorage: FileStorage, originatorId: String) {
        val formatter = DateTimeFormatterBuilder().appendPattern("dd/MM/yyyy").toFormatter()
        var rows = csvReader().readAllWithHeader(File(file))

        csvWriter().open(file) {
            val headers = rows[0].keys.toMutableList()
            headers.addAll(listOf("Status", "Off Ledger ID", "Ledger ID"))
            writeRow(headers)
            for (row in rows) {
                var recordId: String
                val token = BasisToken(
                    id = null,
                    originatorId = originatorId,
                    businessType = row.get("SAOBARTEIN")!!,
                    customerId = row.get("S003")!!,
                    customerGivenName = row.get("AAVNAME"),
                    name1 = row.get("AANAME1"),
                    name2 = row.get("AANAME2"),
                    name3 = row.get("AANAME3"),
                    streetAddress = row.get("AASTRASSE").toString(),
                    city = row.get("AAORT").toString(),
                    postalCode = row.get("AAPLZ").toString(),
                    country = row.get("AALAKENNZ").toString(),
                    taxId = row.get("AASTID").toString(),
                    vatId = row.get("AAUSTID").toString(),
                    crefoId = row.get("AACREFNR").toString(),
                    crefoPd = BigDecimal(row.get("AAPDN")!!.toDouble()),
                    crefoScore = row["AACRFIDXN"]!!.toInt(),
                    dateIndex = LocalDate.parse(row.get("AACRFIDXD")!!.toDate(), formatter),
                    customerIndustryCode = row.get("ANNUMMER").toString(),
                    commercialRegister = row.get("AAHRART").toString(),
                    commercialRegisterNumber = row.get("AAHRNR")!!,
                    contractNumber = row.get("S005")!!.toInt(),
                    paymentCycle = row.get("S428A")!!.toInt(),
                    paymentMethod = PaymentMethod.valueOf(row.get("S429")!!),
                    activationDate = LocalDate.parse(row.get("INMIET")!!.toDate(), formatter),
                    dateOrderIncome = LocalDate.parse(row.get("AE")!!.toDate(), formatter),
                    legalContractStartDate = LocalDate.parse(row.get("VB")!!.toDate(), formatter),
                    legalContractEndDate = LocalDate.parse(row.get("MATURITY")!!.toDate(), formatter),
                    deliveryDate = LocalDate.parse(row.get("ISSUANCE")!!.toDate(), formatter),
                    originalClaim = row.get("URSPFORDER")!!.toBigDecimal(),
                    legalContractTermMoths = row.get("S402")!!.toInt(),
                    assetPurchaseCurrency = row.get("LVWRUNG").toString(),
                    legalContractType = row.get("S401A").toString(),
                    remainingTerm = row.get("S515")!!.toInt(),
                    outstandingClaim = row.get("FORDERUNG")!!.toBigDecimal(),
                    contractStatus = row.get("S498")!!.toInt(),
                    overduePayments = row.get("S570")!!.toInt(),
                    assetClass = row.get("S013").toString(),
                    assetModel = row.get("S408").toString(),
                    assetSerial = row.get("S008LONG").toString(),
                    assetPurchasePrice = BigDecimal(row.get("S424")!!.toDouble()),
                    legalContractResidualValue = row.get("S422")!!.toBigDecimal(),
                    legalContractMonthlyRate = row.get("S420A")!!.toBigDecimal(),
                    legalContractMonthlyInsuranceRate = row.get("S435")!!.toBigDecimal(),
                    legalContractLeasingFactor = row.get("FAKTOR")!!.toBigDecimal(),
                    status = Status.NonStarted,
                    ledgerId = null,
                    fileStorage = fileStorage,
                    manawanTokenId = null,
                    paymentState = null
                )
                recordId = basisTokenRepository.save(token).id!!
                val currentRow = row.toMutableMap()
                currentRow["Status"] = Status.NonStarted.toString()
                currentRow["Off Ledger ID"] = recordId
                currentRow["Ledger ID"] = ""
                writeRow(currentRow.values.toList())
            }
        }
    }
}

fun String.toDate() = this.replace(".", "/")
fun String.toBool() = this == "1"