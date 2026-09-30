package com.r3.ncr.api.service

import com.r3.ncr.api.dto.filter.CustomerRequestFilter
import com.r3.ncr.api.model.Customer
import com.r3.ncr.api.repository.CustomerRepository
import com.r3.ncr.api.repository.projections.CustomerResourcesStatsPj
import com.r3.ncr.api.service.criteria.CriteriaSpecBuilderUtil
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.stereotype.Service
import java.time.LocalDateTime

interface CustomerService {

    fun createCustomer(customer: Customer): String
    fun getCustomerById(customerId: String): Customer
    fun listActiveCustomer(customerRequestFilter: CustomerRequestFilter, pageable: Pageable): Page<Customer>
    fun deleteCustomer(customerId: String)
    fun updateCustomer(customerId: String, modifiedCustomer: Customer): Customer
    fun listCustomerResourcesStats(customerIds: List<String>): Map<String, CustomerResourcesStatsPj>
}

@Service
class CustomerServiceImpl(private val customerRepository: CustomerRepository) : CustomerService {

    override fun createCustomer(customer: Customer): String {
        if (customerRepository.findByCustomerNbr(customer.customerNbr!!) != null) {
            throw DataIntegrityViolationException("Customer either deleted or already exists with customerNbr ${customer.customerNbr}")
        }
        val savedCustomer = customerRepository.save(customer)
        return savedCustomer.id!!
    }

    override fun getCustomerById(customerId: String): Customer = customerRepository.findById(customerId).get()

    override fun listActiveCustomer(customerRequestFilter: CustomerRequestFilter, pageable: Pageable): Page<Customer> {
        return customerRepository.findAll(
            CriteriaSpecBuilderUtil.buildCustomerSpecification(customerRequestFilter),
            pageable
        )
    }

    override fun updateCustomer(customerId: String, modifiedCustomer: Customer): Customer {
        val customer = customerRepository.getReferenceById(customerId);
        return customerRepository.save(
            customer.copy(
                customerName = modifiedCustomer.customerName,
                contactPerson = modifiedCustomer.contactPerson ?: customer.contactPerson,
                primaryEmail = modifiedCustomer.primaryEmail ?: customer.primaryEmail,
                primaryPhone = modifiedCustomer.primaryPhone ?: customer.primaryPhone,
                hqAddressline1 = modifiedCustomer.hqAddressline1 ?: customer.hqAddressline1,
                hqAddressline2 = modifiedCustomer.hqAddressline2 ?: customer.hqAddressline2,
                hqState = modifiedCustomer.hqState ?: customer.hqState,
                hqCity = modifiedCustomer.hqCity ?: customer.hqCity,
                hqPostalcode = modifiedCustomer.hqPostalcode ?: customer.hqPostalcode,
                hqCountry = modifiedCustomer.hqCountry ?: customer.hqCountry,
                updatedBy = modifiedCustomer.updatedBy,
                updatedAt = LocalDateTime.now()
            )
        )
    }

    override fun deleteCustomer(customerId: String) {
        val customer = customerRepository.findById(customerId).orElseThrow {
            error("Customer Id:$customerId  does not exist")
        }
        customerRepository.deleteCustomer(customerId, customer.customerNbr!!)
    }

    override fun listCustomerResourcesStats(customerIds: List<String>): Map<String, CustomerResourcesStatsPj> {
        return customerRepository.findCustomerResourcesStats(customerIds).associateBy { it.customerId }
    }

}