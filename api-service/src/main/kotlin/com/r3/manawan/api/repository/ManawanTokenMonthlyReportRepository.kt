package com.r3.manawan.api.repository

import com.r3.manawan.api.model.ManawanTokenMonthlyReport
import java.time.LocalDate
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.stereotype.Repository

@Repository
interface ManawanTokenMonthlyReportRepository : JpaRepository<ManawanTokenMonthlyReport, String> {

    @Query("select r from ManawanTokenMonthlyReport r where r.investorName = :investorName")
    fun getAllReportsByInvestor(investorName: String): List<ManawanTokenMonthlyReport>

    @Query("select r from ManawanTokenMonthlyReport r")
    fun getAllReports(): List<ManawanTokenMonthlyReport>

    @Query(
        "select r.numberBasisTokens from ManawanTokenMonthlyReport r " +
            "where r.manawanTokenMonthlyReportKey.id = :id and r.manawanTokenMonthlyReportKey.date = :date"
    )
    fun getBasisTokensCountByReport(id: String, date: LocalDate): Int

    @Query("select r from ManawanTokenMonthlyReport r where r.manawanTokenMonthlyReportKey.id = :id")
    fun getTokenReports(id: String): List<ManawanTokenMonthlyReport>

    @Query(
        "select r from ManawanTokenMonthlyReport r where r.manawanTokenMonthlyReportKey.id = :id and r.manawanTokenMonthlyReportKey.date = :date"
    )
    fun getTokenPerformanceReport(id: String, date: LocalDate): ManawanTokenMonthlyReport
}