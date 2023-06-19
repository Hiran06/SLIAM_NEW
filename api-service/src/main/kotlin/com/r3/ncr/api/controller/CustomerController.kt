package com.r3.ncr.api.controller

import com.r3.ncr.api.config.UserGroup
import com.r3.ncr.api.dto.*
import com.r3.ncr.api.dto.filter.CustomerRequestFilter
import com.r3.ncr.api.extensions.formatMessage
import com.r3.ncr.api.extensions.getName
import com.r3.ncr.api.repository.projections.CustomerResourcesStatsPj
import com.r3.ncr.api.service.CustomerService
import com.r3.ncr.api.service.KeycloakManagementService
import org.slf4j.Logger
import org.slf4j.LoggerFactory
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.data.domain.PageRequest
import org.springframework.data.domain.Pageable
import org.springframework.http.HttpHeaders
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.orm.jpa.JpaObjectRetrievalFailureException
import org.springframework.web.bind.annotation.*
import java.security.Principal

@RestController
@RequestMapping("/customers")
class CustomerController(private val customerService: CustomerService, private val userService: KeycloakManagementService) {

    private val logger: Logger = LoggerFactory.getLogger(CustomerController::class.java)

    @PostMapping
    fun createCustomer(principal: Principal?, @RequestBody customerDto: CustomerDto): ResponseEntity<Any?> {
        logger.info("inside create customer()")
        return try {
            val customerId = customerService.createCustomer(customerDto.toModel(principal.getName()))
            customerId.let{
                userService.createSubGroup(customerId, customerDto.customerNbr!!, customerDto.customerName, UserGroup.NCR_CLIENT_GROUP.groupName)
            }
            ResponseEntity(customerService.getCustomerById(customerId).toCustomerDto(), HttpStatus.OK)
        } catch (e: DataIntegrityViolationException) {
            ResponseEntity(
                ErrorResponse(
                    ErrorCodes.DUPLICATE_RECORD_ERROR, e.message,e.formatMessage()
                ), HttpStatus.INTERNAL_SERVER_ERROR
            )
        }
    }

    @GetMapping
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

            if (customerPage.totalElements.toLong() == 0L) {
                ResponseEntity(
                    ErrorResponse(
                        ErrorCodes.RECORD_NOT_FOUND_ERROR, "No Data Found", "No Data Found"
                    ), HttpStatus.NOT_FOUND
                )
            } else {
                val customerProjStatsMap =
                    customerService.listCustomerResourcesStats(customerPage.content.mapNotNull { it.id })

                val headers = HttpHeaders()
                headers.add("X-Total-Count", customerPage.totalElements.toString())
                headers.add("X-PAGE-Count", customerPage.totalPages.toString())
                ResponseEntity(customerPage.content.map { customer ->
                    val customerProjStats = customerProjStatsMap[customer.id]
                    if (customerProjStats == null) {
                        customer.toCustomerDto()
                    } else {
                        customer.toCustomerDto(
                            assetCount = customerProjStats.assetCount,
                            siteCount = customerProjStats.siteCount,
                            contractCount = customerProjStats.contractCount,
                            autoMovedAssetCount = customerProjStats.autoMovedAssetCount,
                            actionRequiredAssetCount = customerProjStats.actionRequiredAssetCount,
                            serviceMismatchAssetCount = customerProjStats.serviceMismatchAssetCount
                        )
                    }
                }, headers, HttpStatus.OK)
            }
        } catch (e: DataIntegrityViolationException) {
            ResponseEntity(
                ErrorResponse(
                    ErrorCodes.RECORD_NOT_FOUND_ERROR, e.message, e.formatMessage()
                ), HttpStatus.NOT_FOUND
            )
        }
    }

    @GetMapping("/{customerId}")
    fun getCustomerById(@PathVariable customerId: String): ResponseEntity<Any?> {
        logger.info("getting customer by id $customerId")
        return try {
            val customer = customerService.getCustomerById(customerId)
            val customerProjStatsMap = customerService.listCustomerResourcesStats(listOf(customerId))

            val customerProjStats = customerProjStatsMap[customer.id]
            val customerDto = if (customerProjStats == null) {
                customer.toCustomerDto()
            } else {
                customer.toCustomerDto(
                    assetCount = customerProjStats.assetCount,
                    siteCount = customerProjStats.siteCount,
                    contractCount = customerProjStats.contractCount,
                    autoMovedAssetCount = customerProjStats.autoMovedAssetCount,
                    actionRequiredAssetCount = customerProjStats.actionRequiredAssetCount,
                    serviceMismatchAssetCount = customerProjStats.serviceMismatchAssetCount
                )
            }
            ResponseEntity(customerDto, HttpStatus.OK)
        } catch (e: Exception) {
            ResponseEntity(
                ErrorResponse(
                    ErrorCodes.RECORD_NOT_FOUND_ERROR, e.message,e.formatMessage()
                ), HttpStatus.NOT_FOUND
            )
        }
    }

    @PutMapping("/{customerId}")
    fun updateCustomer(@PathVariable customerId: String, @RequestBody customerDto: CustomerDto): ResponseEntity<Any?> {
        logger.info("Updating customer by id $customerId")
        return try {
            val customer = customerService.updateCustomer(customerId, customerDto.toModel("0"))
            ResponseEntity(customer.toCustomerDto(), HttpStatus.OK)
        } catch (ex: Exception) {
            when (ex) {
                is IllegalAccessException, is IllegalStateException, is JpaObjectRetrievalFailureException -> {
                    ResponseEntity(
                        ErrorResponse(ErrorCodes.RECORD_NOT_FOUND_ERROR, ex.message, ex.formatMessage()),
                        HttpStatus.NOT_FOUND
                    )
                }

                else -> ResponseEntity(
                    ErrorResponse(
                        ErrorCodes.INVALID_REQUEST_ERROR,
                        ex.message,
                        ex.formatMessage()
                    ), HttpStatus.BAD_REQUEST
                )
            }
        }
    }

    @DeleteMapping("/{customerId}")
    fun deleteCustomerById(@PathVariable customerId: String): ResponseEntity<Any> {
        logger.info("Deleting customer by id $customerId")
        return try {
            customerService.deleteCustomer(customerId)
            ResponseEntity("Customer deleted by id $customerId", HttpStatus.OK)
        } catch (ex: Exception) {
            when (ex) {
                is IllegalAccessException, is IllegalStateException, is JpaObjectRetrievalFailureException -> {
                    ResponseEntity(
                        ErrorResponse(ErrorCodes.RECORD_NOT_FOUND_ERROR, ex.message, ex.formatMessage()),
                        HttpStatus.NOT_FOUND
                    )
                }

                else -> ResponseEntity(
                    ErrorResponse(
                        ErrorCodes.INVALID_REQUEST_ERROR,
                        ex.message,
                        ex.formatMessage()
                    ), HttpStatus.BAD_REQUEST
                )
            }
        }
    }

}
