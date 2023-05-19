package com.r3.ncr.api.repository

import com.r3.ncr.api.model.Asset
import com.r3.ncr.api.model.Customer
import com.r3.ncr.api.repository.projections.CustomerResourcesStatsPj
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
interface CustomerRepository : JpaRepository<Customer, String?>, JpaSpecificationExecutor<Customer> {

    fun findByCustomerNbr(customerNbr: String): Optional<Customer>

    @Query("from Customer c where c.isactive = true and c.isdeleted = false")
    fun listActiveCustomerWithPagination(pageable: Pageable): Page<Customer>

    @Modifying
    @Transactional
    @Query("update Customer set isactive = false, isdeleted = true where id = :customerId")
    fun deleteCustomer(customerId: String)

    @Query(
        """
        select customer.id customerId,
            COUNT(DISTINCT site.ncr_site_id) as siteCount,
            COUNT(DISTINCT asset.item_instance) as assetCount,
            COUNT(DISTINCT contract.contract_nbr) as contractCount,
            COUNT(DISTINCT CASE WHEN asset.auto_moved = true THEN asset.item_instance END) as autoMovedAssetCount,
            COUNT(DISTINCT CASE WHEN asset.action_required = true THEN asset.item_instance END) as actionRequiredAssetCount,
            COUNT(DISTINCT CASE WHEN asset.service_mismatched = true THEN asset.item_instance END) as serviceMismatchAssetCount
        FROM customers customer 
        LEFT JOIN sites as site on (site.customer_id = customer.id) 
        LEFT JOIN assets as asset on (asset.customer_id = customer.id) 
        LEFT JOIN contracts as contract on (contract.customer_id = customer.id) 
        WHERE customer.id IN (:customerIds)
        GROUP BY customer.id
    """,
        nativeQuery = true
    )
    fun findCustomerResourcesStats(customerIds: List<String>): List<CustomerResourcesStatsPj>

}

