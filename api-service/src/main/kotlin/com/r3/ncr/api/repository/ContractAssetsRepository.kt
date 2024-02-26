package com.r3.ncr.api.repository

import com.r3.ncr.api.model.ContractAssets
import com.r3.ncr.cordapp.states.contract.ContractStatus
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.JpaSpecificationExecutor
import org.springframework.data.jpa.repository.Query
import org.springframework.stereotype.Repository

@Repository
interface ContractAssetsRepository : JpaRepository<ContractAssets, String?>, JpaSpecificationExecutor<ContractAssets> {

    @Query("select min(ca) from ContractAssets ca, Contract c where ca.contractId = c.id and ca.contractId = :contractId and c.status= :status and ca.assetId = :assetId")
    fun findByAssetAndContractAndStatus(contractId: String, status: ContractStatus, assetId: String): List<ContractAssets>

    @Query("select min(ca) from ContractAssets ca, Contract c, Asset ast where ca.contractId = c.id and ast.id = ca.assetId and c.customer.id = :customerId and c.status= :status and ast.assetClass = :assetClass")
    fun findContractByAssetClassAndStatus(assetClass: String, customerId: String, status: ContractStatus): List<ContractAssets>

    @Query("select ca.assetId from ContractAssets ca where ca.contractId = :contractId")
    fun findAssetIdByContractId(contractId: String): List<String>

    @Query("select min(ca) from ContractAssets ca, Contract c where c.customer.id = :customerId and c.status= :status")
    fun findFirstByCustomerIdAndStatus(customerId: String, status: ContractStatus): List<ContractAssets>

    @Query("select contractId from ContractAssets ca where ca.assetId = :assetId")
    fun findContractIdByAssetId(assetId: String): List<String>

    @Query("from ContractAssets ca where ca.contractId = :contractId")
    fun findContractAssetsByContractId(contractId: String): List<ContractAssets>

    @Query("from ContractAssets ca where ca.contractId = :contractId and ca.assetId = :assetId")
    fun findContractAssetsByContractIdAndAssetId(contractId: String, assetId: String): List<ContractAssets>
}
