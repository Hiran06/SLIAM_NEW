package com.r3.ncr.api.repository

import com.r3.ncr.api.model.Customer
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Modifying
import org.springframework.data.jpa.repository.Query
import org.springframework.stereotype.Repository
import org.springframework.transaction.annotation.Transactional
import java.util.*

@Repository
interface CustomerRepository : JpaRepository<Customer, String?>{

    fun findByCustomerNbr(customerNbr: String): Optional<Customer>

    @Query("select u from Customer u where u.isactive = true and isdeleted = false")
    fun listActiveCustomer(): List<Customer>

    @Modifying
    @Transactional
    @Query("update Customer set isdeleted = true where id = :id")
    fun deleteCustomer(id: String)

}
