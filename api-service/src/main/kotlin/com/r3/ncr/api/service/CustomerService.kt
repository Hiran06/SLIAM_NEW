package com.r3.ncr.api.service

import com.r3.ncr.api.model.Customer
import com.r3.ncr.api.repository.CustomerRepository
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.stereotype.Service
import java.time.LocalDateTime

interface CustomerService {

    fun createCustomer(customer: Customer): Customer
    fun getCustomerById(customerId: String): Customer
    fun listActiveCustomer(): List<Customer>
    fun deleteCustomer(customerId: String)
    fun updateCustomer(customerId: String, customer: Customer): Customer
}

@Service
class CustomerServiceImpl(val customerRepository: CustomerRepository) : CustomerService {

    override fun createCustomer(customer: Customer): Customer {
        if (customerRepository.findByCustomerNbr(customer.customerNbr).isPresent)
            throw DataIntegrityViolationException("Customer already exists with customerNbr ${customer.customerNbr}")

        return customerRepository.save(customer)
    }

    override fun getCustomerById(customerId: String): Customer = customerRepository.findById(customerId).get()

    override fun listActiveCustomer(): List<Customer> {
        return customerRepository.listActiveCustomer().toList()
    }

    override fun updateCustomer(customerId: String, modifiedCustomer: Customer): Customer {
        val customer = customerRepository.getOne(customerId);
        customer.copy(name = modifiedCustomer.name,
            updatedBy = modifiedCustomer.updatedBy,
            updatedAt = LocalDateTime.now()
        );
        return customerRepository.save(customer)
    }

    override fun deleteCustomer(customerId: String) {
        customerRepository.deleteCustomer(customerId)
    }

}