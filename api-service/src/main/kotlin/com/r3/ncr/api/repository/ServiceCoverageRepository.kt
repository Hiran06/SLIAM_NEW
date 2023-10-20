package com.r3.ncr.api.repository

import com.r3.ncr.api.model.ServiceCoverage
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.stereotype.Repository

@Repository
interface ServiceCoverageRepository : JpaRepository<ServiceCoverage, String?> {

    fun findByCoverage(coverage: String): ServiceCoverage?

}