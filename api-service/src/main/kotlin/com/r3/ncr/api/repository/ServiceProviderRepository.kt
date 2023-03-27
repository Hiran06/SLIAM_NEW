package com.r3.ncr.api.repository

import com.r3.ncr.api.model.Asset
import com.r3.ncr.api.model.ServiceProvider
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
interface ServiceProviderRepository : JpaRepository<ServiceProvider, String?>, JpaSpecificationExecutor<ServiceProvider> {

    fun findByProviderNbr(providerNbr: String): Optional<ServiceProvider>

    @Query("from ServiceProvider c where c.isactive = true and c.isdeleted = false")
    fun listActiveServiceProviderWithPagination(pageable: Pageable): Page<ServiceProvider>

    @Modifying
    @Transactional
    @Query("update ServiceProvider set isactive = false, isdeleted = true where id = :serviceProviderId")
    fun deleteServiceProvider(serviceProviderId: String)

}
