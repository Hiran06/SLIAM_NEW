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
        "SELECT DISTINCT c.contract_nbr, c.contract_modifier, c.id, COUNT(DISTINCT a.id) as asset_count " +
        "FROM services s " +
        "JOIN contracts c ON s.contract_id = c.id " +
        "JOIN assets a ON s.asset_id = a.id " +
        "JOIN customers cust ON cust.id = a.customer_id " +
        "WHERE c.category = 'SERVICE' " +
        "  AND a.asset_class = :assetClass " +
        "  AND s.service_nbr = :serviceNbr " +
        "  AND s.is_active = true " +
        "  AND a.id != :assetId " +
        "  AND cust.customer_nbr = :customerNbr " +
        "GROUP BY c.contract_nbr, c.contract_modifier, c.id",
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
            SELECT DISTINCT ON (service_nbr) *
            FROM services
            WHERE contract_id = :contractId
              AND is_active = true
            ORDER BY service_nbr, updated_at DESC
        """,
        nativeQuery = true
    )
    fun findDistinctServicesByContractId(contractId: String): List<Entitlement>

    @Query("select * from services where asset_id in (:assetIds) and is_active = true", nativeQuery = true)
    fun findServicesByAssetIds(assetIds: Set<String>): List<Entitlement>
}
