package com.r3.ncr.api.repository

import com.r3.ncr.api.model.ContractAssets
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.JpaSpecificationExecutor
import org.springframework.stereotype.Repository

@Repository
interface ContractAssetsRepository : JpaRepository<ContractAssets, String?>, JpaSpecificationExecutor<ContractAssets> {


}
