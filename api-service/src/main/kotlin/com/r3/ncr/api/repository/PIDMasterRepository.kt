package com.r3.ncr.api.repository

import com.r3.ncr.api.model.PIDMaster
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Modifying
import org.springframework.data.jpa.repository.Query
import org.springframework.stereotype.Repository
import org.springframework.transaction.annotation.Transactional

@Repository
interface PIDMasterRepository : JpaRepository<PIDMaster, String?> {

    fun findByProductId(productId: String): PIDMaster?

    @Query("SELECT * FROM  pid_master pm WHERE pm.pid IN (:productIds)", nativeQuery = true)
    fun findByProductIds(productIds: List<String>): List<PIDMaster>

    fun findByIsProcessed(isProcessed: Boolean): List<PIDMaster>

    @Modifying
    @Transactional
    @Query("update PIDMaster set isProcessed = :status")
    fun updateProcessedStatus(status: Boolean)

    @Modifying
    @Transactional
    @Query("delete from PIDMaster where isProcessed = false")
    fun deleteUnprocessed()

    @Query("SELECT DISTINCT pm.productId FROM PIDMaster pm WHERE pm.productId IS NOT NULL")
    fun findDistinctProductIds(): List<String>
}