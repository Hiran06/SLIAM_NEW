package com.r3.ncr.api.repository

import com.r3.ncr.api.model.ManualUpdateRequest
import com.r3.ncr.api.model.enum.ManualUpdateStatus
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.JpaSpecificationExecutor
import org.springframework.data.jpa.repository.Query
import org.springframework.stereotype.Repository
import java.time.LocalDate

@Repository
interface ManualUpdateRequestRepository : JpaRepository<ManualUpdateRequest, String?>, JpaSpecificationExecutor<ManualUpdateRequest> {
    @Query("select r.status, count(r) from ManualUpdateRequest r group by r.status")
    fun countGroupedByStatus(): List<Array<Any>>
}

