package com.r3.ncr.api.repository

import com.r3.ncr.api.model.Customer
import com.r3.ncr.api.repository.projections.CustomerResourcesStatsPj
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.JpaSpecificationExecutor
import org.springframework.data.jpa.repository.Modifying
import org.springframework.data.jpa.repository.Query
import org.springframework.stereotype.Repository
import org.springframework.transaction.annotation.Transactional
import java.util.*

@Repository
interface AssetClassServiceMapRepository : JpaRepository<Customer, String?> {


}

