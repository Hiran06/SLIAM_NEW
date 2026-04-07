package com.r3.ncr.api.repository

import com.r3.ncr.api.model.CustomerSiteRaw
import com.r3.ncr.api.model.PIDMaster
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Modifying
import org.springframework.data.jpa.repository.Query
import org.springframework.stereotype.Repository
import org.springframework.transaction.annotation.Transactional

@Repository
interface CustomerSiteRawRepository : JpaRepository<CustomerSiteRaw, String?>{
    fun findBySiteNbr(siteNbr: String): CustomerSiteRaw?

    @Query("select * from customer_site_raw where site_nbr in (:siteNbrs)", nativeQuery = true)
    fun findAllBySiteNbrs(siteNbrs: List<String>): List<CustomerSiteRaw>
}