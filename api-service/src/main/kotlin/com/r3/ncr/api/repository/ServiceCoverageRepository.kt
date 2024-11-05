package com.r3.ncr.api.repository

import com.r3.ncr.api.model.ServiceCoverage
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.stereotype.Repository

@Repository
interface ServiceCoverageRepository : JpaRepository<ServiceCoverage, String?> {

    @Query("select distinct sc from ServiceCoverage sc "+
            "join fetch sc.serviceCoverageWeekDays where "+
            "sc.coverage = :coverage and sc.isactive = true and sc.isdeleted = false")
    fun findByCoverage(coverage: String): ServiceCoverage?

}