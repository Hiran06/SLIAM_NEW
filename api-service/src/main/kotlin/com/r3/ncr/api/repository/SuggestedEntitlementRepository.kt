package com.r3.ncr.api.repository

import com.r3.ncr.api.model.SuggestedEntitlement
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.JpaSpecificationExecutor
import org.springframework.data.jpa.repository.Modifying
import org.springframework.data.jpa.repository.Query
import org.springframework.stereotype.Repository
import org.springframework.transaction.annotation.Transactional
import java.util.*

@Repository
interface SuggestedEntitlementRepository : JpaRepository<SuggestedEntitlement, String?>, JpaSpecificationExecutor<SuggestedEntitlement> {


    @Modifying
    @Transactional
    @Query("update SuggestedEntitlement set isactive = false where assetId = :assetId")
    fun deleteAssetSuggestedEntitlements(assetId: String)


    @Query("select e from SuggestedEntitlement e where e.assetId =:assetId and e.isactive = true")
    fun findSuggestedServicesByAssetId(assetId: String): List<SuggestedEntitlement>
}
