package com.r3.manawan.api.repository

import com.r3.manawan.api.model.MonthlyReport
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.stereotype.Repository

@Repository
interface MonthlyUpdateRepository : JpaRepository<MonthlyReport, String?> {

    @Query("select f.weeklyReports from FileStorage f where f.id = :id")
    fun getAllWeeklyReportsByFileStorage(id: String): List<MonthlyReport>
}