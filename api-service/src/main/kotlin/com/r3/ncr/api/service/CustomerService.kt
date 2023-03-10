package com.r3.ncr.api.service

import com.r3.ncr.api.model.Customer
import com.r3.ncr.api.repository.CustomerRepository
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.stereotype.Service
import java.time.LocalDateTime
import java.util.UUID

interface CustomerService {

    fun createCustomer(customer: Customer): String
    fun getCustomerById(customerId: String): Customer
    fun listActiveCustomer(pageable: Pageable): Page<Customer>
    fun deleteCustomer(customerId: String)
    fun updateCustomer(customerId: String, customer: Customer): Customer
}

@Service
class CustomerServiceImpl(private val customerRepository: CustomerRepository) : CustomerService {

    override fun createCustomer(customer: Customer): String {
        if (customerRepository.findByCustomerNbr(customer.customerNbr).isPresent)
            throw DataIntegrityViolationException("Customer either deleted or exists with customerNbr ${customer.customerNbr}")
        val uuid = UUID.randomUUID().toString()
        customerRepository.save(customer.copy(id = uuid))
        return uuid
    }

    override fun getCustomerById(customerId: String): Customer = customerRepository.findById(customerId).get()

    override fun listActiveCustomer(pageable: Pageable): Page<Customer> {
        return customerRepository.listActiveCustomerWithPagination(pageable)
    }

    override fun updateCustomer(customerId: String, modifiedCustomer: Customer): Customer {
        val customer = customerRepository.getOne(customerId);
        return customerRepository.save(
            customer.copy(
                customerName = modifiedCustomer.customerName,
                contactPerson = modifiedCustomer.contactPerson,
                primaryEmail = modifiedCustomer.primaryEmail,
                primaryPhone = modifiedCustomer.primaryPhone,
                hqAddressline1 = modifiedCustomer.hqAddressline1,
                hqAddressline2 = modifiedCustomer.hqAddressline2,
                hqState = modifiedCustomer.hqState,
                hqCity = modifiedCustomer.hqCity,
                hqPostalcode = modifiedCustomer.hqPostalcode,
                hqCountry = modifiedCustomer.hqCountry,
                updatedBy = modifiedCustomer.updatedBy,
                updatedAt = LocalDateTime.now()
            )
        )
    }

    override fun deleteCustomer(customerId: String) {
        customerRepository.findById(customerId).orElseThrow {
            error("Customer Id:$customerId  does not exist")
        }
        customerRepository.deleteCustomer(customerId)
    }

}