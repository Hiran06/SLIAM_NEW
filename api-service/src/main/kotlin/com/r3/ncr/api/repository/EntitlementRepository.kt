package com.r3.ncr.api.repository

import com.r3.ncr.api.model.Contract
import com.r3.ncr.api.model.Entitlement
import com.r3.ncr.cordapp.states.ServiceCategory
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
interface EntitlementRepository : JpaRepository<Entitlement, String?>, JpaSpecificationExecutor<Entitlement> {

    @Query("from Entitlement u where u.contractId = :contractId and u.serviceNbr = :serviceNbr and u.isactive = true and isdeleted = false")
    fun findOneByContractAndServiceNbr(contractId: String, serviceNbr: String): Optional<Entitlement>

    @Query("from Entitlement u where u.assetId = :assetId and u.serviceNbr = :serviceNbr and u.isactive = true and isdeleted = false")
    fun findOneByAssetAndServiceNbr(assetId: String, serviceNbr: String): Optional<Entitlement>

    @Modifying
    @Transactional
    @Query("update Entitlement set isactive = false, isdeleted = true where id = :serviceId")
    fun deleteAssetContractEntitlement(serviceId: String)

}
