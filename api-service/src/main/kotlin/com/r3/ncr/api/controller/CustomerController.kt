package com.r3.ncr.api.controller


import com.r3.ncr.api.dto.*
import com.r3.ncr.api.dto.filter.CustomerRequestFilter
import com.r3.ncr.api.exception.ExceptionMessages.Companion.DUPLICATE_RECORD
import com.r3.ncr.api.exception.ExceptionMessages.Companion.INTERNAL_ERROR
import com.r3.ncr.api.exception.ExceptionMessages.Companion.RECORD_NOT_FOUND
import com.r3.ncr.api.extensions.HEADER_PAGINATION_PAGE_COUNT
import com.r3.ncr.api.extensions.HEADER_PAGINATION_TOTAL_COUNT
import com.r3.ncr.api.extensions.formatMessage
import com.r3.ncr.api.extensions.loginId
import com.r3.ncr.api.service.CustomerService
import com.r3.ncr.api.service.UserInfoService
import jakarta.servlet.http.HttpSession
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
class CustomerController(
    private val customerService: CustomerService,
    private val userInfoService: UserInfoService
) {

    private val logger: Logger = LoggerFactory.getLogger(CustomerController::class.java)

    @PostMapping
    fun createCustomer(principal: Principal, @RequestBody customerDto: CustomerDto): ResponseEntity<Any?> {
        logger.info("inside create customer()")
        return try {
            val customerId = customerService.createCustomer(customerDto.toModel(principal.loginId()))
            ResponseEntity(customerService.getCustomerById(customerId).toCustomerDto(), HttpStatus.OK)
        } catch (e: DataIntegrityViolationException) {
            logger.error(e.formatMessage())
            ResponseEntity(
                ErrorResponse(
                    ErrorCodes.DUPLICATE_RECORD_ERROR, DUPLICATE_RECORD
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
        @RequestParam(defaultValue = "50") size: Int,
        @RequestParam(defaultValue = "customerNbr") sortBy: String,
        @RequestParam(defaultValue = "asc") sortOrder: String,
        httpSession: HttpSession
    ): ResponseEntity<Any?> {
        logger.info("getting active customer list")
        return try {
            val pageable: Pageable = PageRequest.of(page, size)
            val userInfo = userInfoService.getLoggedInUserDetails(httpSession)

            var mcns : List<String>? = null
            if(!userInfo.isAdmin()) {
                mcns = userInfo.mcns?: emptyList()
                if(userInfo.isNCRUser()){
                    if(mcns.isEmpty()) mcns = null
                }
            }
            //var isProjectionSort = false

            val sortColumn =
                if(sortBy == "customerNbr" || sortBy == "customerName") {
                    sortBy
                }else{
                    // isProjectionSort = true
                    "customerNbr"
                }

            val customerPage = customerService.listActiveCustomer(
                CustomerRequestFilter(
                    customerNbr = customerNbr,
                    mcns = mcns,
                    customerName = customerName,
                    searchKeyword = searchKeyword,
                    active = active,
                    sortBy = sortBy,
                    sortOrder = sortOrder
                ), pageable
            )

            if (customerPage.totalElements.toLong() == 0L) {
                ResponseEntity(
                    ErrorResponse(
                        ErrorCodes.RECORD_NOT_FOUND_ERROR, RECORD_NOT_FOUND
                    ), HttpStatus.NOT_FOUND
                )
            } else {
                val customerProjStatsMap =
                    customerService.listCustomerResourcesStats(customerPage.content.mapNotNull { it.id })

                val headers = HttpHeaders()
                headers.add(HEADER_PAGINATION_TOTAL_COUNT, customerPage.totalElements.toString())
                headers.add(HEADER_PAGINATION_PAGE_COUNT, customerPage.totalPages.toString())
                ResponseEntity(customerPage.content.map { customer ->
                    val customerProjStats = customerProjStatsMap[customer.id]
                    if (customerProjStats == null) {
                        customer.toCustomerDto()
                    } else {
                        customer.toCustomerDto(customerProjStats)
                    }
                }, headers, HttpStatus.OK)
            }
        } catch (e: DataIntegrityViolationException) {
            logger.error(e.formatMessage())
            ResponseEntity(
                ErrorResponse(
                    ErrorCodes.RECORD_NOT_FOUND_ERROR, RECORD_NOT_FOUND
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
                customer.toCustomerDto(customerProjStats)
            }
            ResponseEntity(customerDto, HttpStatus.OK)
        } catch (e: Exception) {
            logger.error(e.formatMessage())
            ResponseEntity(
                ErrorResponse(
                    ErrorCodes.RECORD_NOT_FOUND_ERROR, RECORD_NOT_FOUND
                ), HttpStatus.NOT_FOUND
            )
        }
    }

    @PutMapping("/{customerId}")
    fun updateCustomer(principal: Principal, @PathVariable customerId: String, @RequestBody customerDto: CustomerDto): ResponseEntity<Any?> {
        logger.info("Updating customer by id $customerId")
        return try {
            val customer = customerService.updateCustomer(customerId, customerDto.toModel(principal.loginId()))
            ResponseEntity(customer.toCustomerDto(), HttpStatus.OK)
        } catch (ex: Exception) {
            when (ex) {
                is IllegalAccessException, is IllegalStateException, is JpaObjectRetrievalFailureException -> {
                    logger.warn(ex.formatMessage())
                    ResponseEntity(
                        ErrorResponse(ErrorCodes.RECORD_NOT_FOUND_ERROR, RECORD_NOT_FOUND),
                        HttpStatus.NOT_FOUND
                    )
                }

                else -> {
                    logger.error(ex.formatMessage())
                    ResponseEntity(
                        ErrorResponse(
                            ErrorCodes.INVALID_REQUEST_ERROR,
                            INTERNAL_ERROR
                        ), HttpStatus.BAD_REQUEST
                    )
                }
            }
        }
    }

}