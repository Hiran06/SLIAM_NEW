package com.r3.ncr.api.repository

import com.r3.ncr.api.model.Asset
import com.r3.ncr.api.model.Customer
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

}
