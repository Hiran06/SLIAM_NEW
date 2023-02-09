package com.r3.manawan.api.service

import com.github.doyaaaaaken.kotlincsv.dsl.csvReader
import com.r3.manawan.api.model.BasisToken
import com.r3.manawan.api.model.FileStorage
import com.r3.manawan.api.model.MonthlyReport
import com.r3.manawan.api.model.enum.Status
import com.r3.manawan.api.repository.BasisTokenRepository
import com.r3.manawan.api.repository.MonthlyUpdateRepository
import java.io.File
import java.util.Optional
import java.util.Random
import kotlin.math.absoluteValue
import org.junit.Assert.assertEquals
import org.junit.Test
import org.mockito.kotlin.any
import org.mockito.kotlin.doReturn
import org.mockito.kotlin.mock
import org.mockito.kotlin.verify

class OffLedgerServiceTest {

    val creationFilename = "src/test/resources/OffLedgerServiceTest-basis-tokens-for-creation.csv"
    val updateFilename = "src/test/resources/OffLedgerServiceTest-basis-tokens-for-ledger-id-update.csv"
    val monthlyFilename = "src/test/resources/OfflineLedgerServiceTest-monthly-update.csv"

    fun createTestFile(sourceFilename: String): File {
        val testFilename = "tokens-${Random().nextInt().absoluteValue}.csv"
        val file = File(sourceFilename)
        val testFile = File(testFilename)
        file.copyTo(testFile)
        return testFile
    }

    @Test
    fun test_file_updated_with_ledger_columns() {
        val testFile = createTestFile(creationFilename)

        val mockBasisToken = mock<BasisToken> {
            on { id } doReturn "12345"
        }

        val mockBasisTokenRepo = mock<BasisTokenRepository> {
            on { save(any<BasisToken>()) } doReturn mockBasisToken
        }

        val mockMonthlyUpdateRepo = mock<MonthlyUpdateRepository> {
        }

        val sut = OffLedgerService(mockBasisTokenRepo, mockMonthlyUpdateRepo)

        sut.saveTokensFromFile(testFile.absolutePath, FileStorage(), "OriginatorA")

        val updatedRows = csvReader().readAllWithHeader(testFile)
        assertEquals("12345", updatedRows[0].get("Off Ledger ID"))
        assertEquals(Status.NonStarted.name, updatedRows[0].get("Status"))
        assertEquals("", updatedRows[0].get("Ledger ID"))
    }

    @Test
    fun test_file_updated_with_ledger_id() {
        val testFile = createTestFile(updateFilename)

        val mockBasisToken = mock<BasisToken> {
            on { status } doReturn Status.Completed
            on { ledgerId } doReturn "123"
        }

        val mockBasisTokenRepo = mock<BasisTokenRepository> {
            on { findById("1") } doReturn Optional.of(mockBasisToken)
        }

        val mockMonthlyUpdateRepo = mock<MonthlyUpdateRepository> {
        }

        val sut = OffLedgerService(mockBasisTokenRepo, mockMonthlyUpdateRepo)

        sut.updateFileWithLedgerId(testFile.absolutePath)

        val updatedRows = csvReader().readAllWithHeader(testFile)
        assertEquals("123", updatedRows[0].get("Ledger ID"))
        assertEquals(Status.Completed.name, updatedRows[0].get("Status"))
    }

    @Test
    fun monthly_updates_saved_to_repo() {
        val mockMonthlyReport = mock<MonthlyReport> {}
        val mockMonthlyUpdateRepo = mock<MonthlyUpdateRepository> {
            on { save(any<MonthlyReport>()) } doReturn mockMonthlyReport
        }
        val mockBasisTokenRepo = mock<BasisTokenRepository> {}

        val sut = OffLedgerService(mockBasisTokenRepo, mockMonthlyUpdateRepo)

        sut.monthlyTokenUpdateReport(File(monthlyFilename).absolutePath, FileStorage(), "OriginatorA")

        verify(mockMonthlyUpdateRepo).save(any<MonthlyReport>())
    }
}