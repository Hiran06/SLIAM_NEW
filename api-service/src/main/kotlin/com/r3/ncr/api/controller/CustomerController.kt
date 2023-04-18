package com.r3.ncr.api.controller

import com.r3.ncr.api.config.UserGroup
import com.r3.ncr.api.dto.*
import com.r3.ncr.api.dto.filter.CustomerRequestFilter
import com.r3.ncr.api.extensions.getName
import com.r3.ncr.api.service.CustomerService
import com.r3.ncr.api.service.KeycloakManagementService
import com.r3.ncr.cordapp.states.asset.AssetStatus
import org.slf4j.Logger
import org.slf4j.LoggerFactory
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.data.domain.PageRequest
import org.springframework.data.domain.Pageable
import org.springframework.http.HttpHeaders
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.orm.jpa.JpaObjectRetrievalFailureException
import org.springframework.security.access.prepost.PreAuthorize
import org.springframework.web.bind.annotation.*
import java.lang.IllegalStateException
import java.security.Principal

@RestController
@RequestMapping("/customers")
class CustomerController(private var customerService: CustomerService, private var userService: KeycloakManagementService) {

    private val logger: Logger = LoggerFactory.getLogger(CustomerController::class.java)

    @PostMapping
    //@PreAuthorize("hasAuthority('ncr-admin')")
    fun createCustomer(principal: Principal?, @RequestBody customerDto: CustomerDto): ResponseEntity<Any?> {
        return try {
            val customerId = customerService.createCustomer(customerDto.toModel(principal.getName()))
            customerId.let{
                userService.createSubGroup(customerId, customerDto.customerNbr!!, customerDto.customerName, UserGroup.NCR_CLIENT_GROUP.groupName)
            }
            ResponseEntity(customerService.getCustomerById(customerId).toCustomerDto(), HttpStatus.OK)
        } catch (e: DataIntegrityViolationException) {
            ResponseEntity(
                ErrorResponse(
                    ErrorCodes.DUPLICATE_RECORD_ERROR, e.message,
                    (" Cause: " + e.cause + " "+e.cause?.cause) ?: e.message
                ), HttpStatus.INTERNAL_SERVER_ERROR
            )
        }
    }

    @GetMapping
    //@PreAuthorize("hasAuthority('ncr-admin')")
    fun listActiveCustomer(
        @RequestParam searchKeyword: String?,
        @RequestParam customerNbr: String?,
        @RequestParam customerName: String?,
        @RequestParam active: Boolean?,
        @RequestParam(defaultValue = "0") page: Int,
        @RequestParam(defaultValue = "50") size: Int
    ): ResponseEntity<Any?> {
        logger.info("getting active customer list")
        return try {
            val pageable: Pageable = PageRequest.of(page, size)
            val customerPage = customerService.listActiveCustomer(CustomerRequestFilter(
                customerNbr = customerNbr,
                customerName = customerName,
                searchKeyword = searchKeyword,
                active = active
            ), pageable)

            val headers = HttpHeaders()
            headers.add("X-Total-Count", customerPage.totalElements.toString())
            headers.add("X-PAGE-Count", customerPage.totalPages.toString())
            ResponseEntity(customerPage.content.map { it.toCustomerDto() }.toMutableList(), headers, HttpStatus.OK)
        } catch (e: DataIntegrityViolationException) {
            ResponseEntity(
                ErrorResponse(
                    ErrorCodes.RECORD_NOT_FOUND_ERROR, e.message,
                    (" Cause: " + e.cause + " "+e.cause?.cause) ?: e.message
                ), HttpStatus.NOT_FOUND
            )
        }
    }

    @GetMapping("/{customerId}")
    //@PreAuthorize("hasAnyAuthority('ncr-client', 'ncr-admin')")
    fun getCustomerById(@PathVariable customerId: String): ResponseEntity<Any?> {
        logger.info("getting customer by id $customerId")
        return try {
            val customer = customerService.getCustomerById(customerId)
            ResponseEntity(customer.toCustomerDto(), HttpStatus.OK)
        } catch (e: Exception) {
            ResponseEntity(
                ErrorResponse(
                    ErrorCodes.RECORD_NOT_FOUND_ERROR, e.message,
                    (" Cause: " + e.cause + " "+e.cause?.cause) ?: e.message
                ), HttpStatus.NOT_FOUND
            )
        }
    }

    @PutMapping("/{customerId}")
    //@PreAuthorize("hasAuthority('ncr-admin')")
    fun updateCustomer(@PathVariable customerId: String, @RequestBody customerDto: CustomerDto): ResponseEntity<Any?> {
        logger.info("Updating customer by id $customerId")
        return try {
            val customer = customerService.updateCustomer(customerId, customerDto.toModel("0"))
            ResponseEntity(customer.toCustomerDto(), HttpStatus.OK)
        } catch (ex: Exception) {
            when (ex) {
                is IllegalAccessException, is IllegalStateException, is JpaObjectRetrievalFailureException -> {
                    ResponseEntity(
                        ErrorResponse(ErrorCodes.RECORD_NOT_FOUND_ERROR, ex.message, " Cause: " + ex.cause + " "+ex.cause?.cause),
                        HttpStatus.NOT_FOUND
                    )
                }

                else -> ResponseEntity(
                    ErrorResponse(
                        ErrorCodes.INVALID_REQUEST_ERROR,
                        ex.message,
                        " Cause: " + ex.cause + " "+ex.cause?.cause
                    ), HttpStatus.BAD_REQUEST
                )
            }
        }
    }

    @DeleteMapping("/{customerId}")
    //@PreAuthorize("hasAuthority('ncr-admin')")
    fun deleteCustomerById(@PathVariable customerId: String): ResponseEntity<Any> {
        logger.info("Deleting customer by id $customerId")
        return try {
            customerService.deleteCustomer(customerId)
            ResponseEntity("Customer deleted by id $customerId", HttpStatus.OK)
        } catch (ex: Exception) {
            when (ex) {
                is IllegalAccessException, is IllegalStateException, is JpaObjectRetrievalFailureException -> {
                    ResponseEntity(
                        ErrorResponse(ErrorCodes.RECORD_NOT_FOUND_ERROR, ex.message, " Cause: " + ex.cause + " "+ex.cause?.cause),
                        HttpStatus.NOT_FOUND
                    )
                }

                else -> ResponseEntity(
                    ErrorResponse(
                        ErrorCodes.INVALID_REQUEST_ERROR,
                        ex.message,
                        " Cause: " + ex.cause + " "+ex.cause?.cause
                    ), HttpStatus.BAD_REQUEST
                )
            }
        }
    }

}
