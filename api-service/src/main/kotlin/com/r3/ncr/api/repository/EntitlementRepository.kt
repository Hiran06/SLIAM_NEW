package com.r3.ncr.api.repository

import com.r3.ncr.api.model.Contract
import com.r3.ncr.api.model.Entitlement
import com.r3.ncr.api.repository.projections.CombinedServiceProjection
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

    @Query("select distinct e.serviceNbr from Entitlement e where e.assetId in (:assetIds)")
    fun findServiceNbrByAssetIds(assetIds: List<String>): List<String>

    @Query(
        "select c.contract_nbr, c.contract_modifier, c.id, count(*) from services s, contracts c, assets a, customers cust" +
                " where s.contract_id = c.id and s.asset_id = a.id and c.category = 'SERVICE'" +
                " and a.customer_id = cust.id and a.asset_class = :assetClass and s.service_nbr = :serviceNbr and s.is_active = true" +
                " and a.id != :assetId and cust.customer_nbr = :customerNbr group by c.contract_nbr, c.contract_modifier, c.id",
        nativeQuery = true
    )
    fun findAlternativeContractsForAssetClassAndService(
        assetId: String,
        customerNbr: String,
        serviceNbr: String,
        assetClass: String
    ): List<Array<Any>>

    @Query(
        "select case when exists (select s.id from services s, assets a, customers c where s.asset_id is not null and s.asset_id = a.id" +
        " and s.is_active = true and a.customer_id = c.id and c.customer_nbr = :customerNbr) then true else false end",
        nativeQuery = true
    )
    fun findAssetsWithServicesCount(customerNbr: String): Boolean

    @Query(
        "select c.contract_nbr, c.contract_modifier from services s, contracts c " +
        "where s.contract_id = c.id and s.service_nbr = :serviceNbr and s.service_status = 'ACTIVE'" +
        "and s.contract_id in (select contract_id from contract_assets where asset_id = :assetId and is_active = true)",
        nativeQuery = true
    )
    fun findContractForAssetAndService(
        assetId: String,
        serviceNbr: String
    ): List<Array<Any>>

    @Query("select * from services where asset_id = :assetId and is_active = true", nativeQuery = true)
    fun findServicesByAssetId(assetId: String): List<Entitlement>

    @Query("select * from services where contract_id = :contractId and is_active = true", nativeQuery = true)
    fun findServicesByContractId(contractId: String): List<Entitlement>


    @Query(
        value = """
        SELECT
            st.service_type                              AS serviceType,
            st.service_description                       AS serviceDescription,
            s.service_nbr                                AS serviceNbr,
            c.contract_modifier                          AS contractModifier,
            c.contract_nbr                               AS contractNbr,
            CAST(s.service_status AS VARCHAR)            AS serviceStatus,
            CAST(se.recommended_action AS VARCHAR)       AS recommendedAction
        FROM services s
        LEFT JOIN service_types st ON st.service_nbr = s.service_nbr
        LEFT JOIN contracts c ON c.id = s.contract_id
        LEFT JOIN suggested_entitlements se ON se.service_nbr = s.service_nbr 
            AND se.asset_id = s.asset_id 
            AND se.is_active = true 
            AND se.active_in_view = true
        WHERE s.asset_id = :assetId
          AND s.is_active = true
          AND s.is_deleted = false

        UNION ALL

        SELECT
            st.service_type                              AS serviceType,
            st.service_description                       AS serviceDescription,
            se.service_nbr                               AS serviceNbr,
            c.contract_modifier                          AS contractModifier,
            c.contract_nbr                               AS contractNbr,
            CASE
                WHEN se.recommended_action = 'ADD' THEN 'PROPOSED'
                ELSE CAST(se.service_status AS VARCHAR)
            END                                          AS serviceStatus,
            CAST(se.recommended_action AS VARCHAR)       AS recommendedAction
        FROM suggested_entitlements se
        LEFT JOIN service_types st ON st.service_nbr = se.service_nbr
        LEFT JOIN contracts c ON c.id = se.contract_id
        WHERE se.asset_id = :assetId
          AND se.is_active = true
          AND se.active_in_view = true
          AND NOT EXISTS (
              SELECT 1 FROM services s2 
              WHERE s2.service_nbr = se.service_nbr 
                AND s2.asset_id = se.asset_id
                AND s2.is_active = true
                AND s2.is_deleted = false
          )
    """,
        nativeQuery = true
    )
    fun findCombinedServicesForAsset(assetId: String): List<CombinedServiceProjection>
    
}
