package com.r3.ncr.api.controller

import com.r3.ncr.api.dto.CustomerDto
import com.r3.ncr.api.dto.toCustomerDto
import com.r3.ncr.api.dto.toModel
import com.r3.ncr.api.dto.toUserDto
import com.r3.ncr.api.exception.CustomerNotFoundException
import com.r3.ncr.api.model.Customer
import com.r3.ncr.api.service.CustomerService
import org.slf4j.Logger
import org.slf4j.LoggerFactory
import org.springframework.dao.DataAccessException
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.orm.jpa.JpaObjectRetrievalFailureException
import org.springframework.web.bind.annotation.*

@RestController
@RequestMapping("/v1/customers")
class CustomerController(private var customerService: CustomerService) {

    private val logger: Logger = LoggerFactory.getLogger(CustomerController::class.java)

    @PostMapping
    //@PreAuthorize("hasAuthority('ncr')")
    fun createCustomer(@RequestBody customerDto: CustomerDto): ResponseEntity<Any?> {
        return try {
            val customerId = customerService.createCustomer(customerDto.toModel("0"))
            ResponseEntity(customerId, HttpStatus.OK)
        } catch (e: DataIntegrityViolationException) {
            ResponseEntity(HttpStatus.BAD_REQUEST)
        }
    }

    @GetMapping
    fun listActiveCustomer(): ResponseEntity<List<CustomerDto>?> {
        logger.info("getting active user list")
        return try {
            val customerList = customerService.listActiveCustomer()
            ResponseEntity(customerList.map { it.toCustomerDto() }.toMutableList(), HttpStatus.OK)
        } catch (e: DataIntegrityViolationException) {
            ResponseEntity(HttpStatus.BAD_REQUEST)
        }
    }

    @GetMapping("/{customerId}")
    fun getCustomerById(@PathVariable customerId: String): ResponseEntity<Any?> {
        logger.info("getting customer by id $customerId")
        return try {
            val customer = customerService.getCustomerById(customerId)
            ResponseEntity(customer.toCustomerDto(), HttpStatus.OK)
        } catch (e: JpaObjectRetrievalFailureException) {
            ResponseEntity(HttpStatus.NOT_FOUND)
        } catch (e: DataIntegrityViolationException) {
            ResponseEntity(HttpStatus.BAD_REQUEST)
        }
    }

    @PutMapping("/{customerId}")
    fun updateCustomer(@PathVariable customerId: String, @RequestBody customerDto: CustomerDto): ResponseEntity<Any?> {
        logger.info("Updating customer by id $customerId")
        return try {
            val customer = customerService.updateCustomer(customerId, customerDto.toModel("0"))
            ResponseEntity(customer.toCustomerDto(), HttpStatus.OK)
        } catch (e: DataIntegrityViolationException) {
            ResponseEntity(HttpStatus.BAD_REQUEST)
        } catch (e: JpaObjectRetrievalFailureException) {
            ResponseEntity(HttpStatus.NOT_FOUND)
        } catch(e: Exception){
            //logger.error("Exception occurred: $e")
            ResponseEntity(HttpStatus.BAD_REQUEST)
        }
    }

    @DeleteMapping("/{customerId}")
    fun deleteCustomerById(@PathVariable customerId: String): ResponseEntity<String> {
        logger.info("Deleting customer by id $customerId")
        return try {
            customerService.deleteCustomer(customerId)
            ResponseEntity("Customer deleted by id $customerId", HttpStatus.OK)
        } catch (e: JpaObjectRetrievalFailureException) {
            ResponseEntity(HttpStatus.NOT_FOUND)
        } catch (e: DataIntegrityViolationException) {
            ResponseEntity(HttpStatus.BAD_REQUEST)
        }
    }

}
