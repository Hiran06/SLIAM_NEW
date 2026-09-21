package com.r3.ncr.api.repository

import com.r3.ncr.api.model.Asset
import com.r3.ncr.api.model.AssetScanData
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.JpaSpecificationExecutor
import org.springframework.data.jpa.repository.Query
import org.springframework.stereotype.Repository

@Repository
interface AssetScanDataRepository : JpaRepository<AssetScanData, String?>, JpaSpecificationExecutor<AssetScanData> {

    @Query("from AssetScanData a where a.id in (:srRefs)")
    fun findBySrRef(srRefs: List<String>): List<AssetScanData>
}