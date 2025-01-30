package com.r3.ncr.api.controller

import com.r3.ncr.api.dto.ErrorCodes
import com.r3.ncr.api.dto.ErrorResponse
import com.r3.ncr.api.dto.filter.CustomerRequestFilter
import com.r3.ncr.api.dto.toCustomerDto
import com.r3.ncr.api.extensions.HEADER_PAGINATION_PAGE_COUNT
import com.r3.ncr.api.extensions.HEADER_PAGINATION_TOTAL_COUNT
import com.r3.ncr.api.extensions.formatMessage
import com.r3.ncr.api.service.CustomerMapService
import com.r3.ncr.api.service.CustomerService
import org.slf4j.Logger
import org.slf4j.LoggerFactory
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.data.domain.PageRequest
import org.springframework.data.domain.Pageable
import org.springframework.http.HttpHeaders
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/customer-map")
class CustomerMapController(
    private val customerMapService: CustomerMapService
) {

    private val logger: Logger = LoggerFactory.getLogger(CustomerMapController::class.java)

    @GetMapping
    fun listCustomerMap(
        @RequestParam paramMap: MutableMap<String, String>,
        @RequestParam(defaultValue = "0") page: Int,
        @RequestParam(defaultValue = "50") size: Int
    ): ResponseEntity<Any?> {
        logger.info("getting customer map list")
        return try {
            val pageable: Pageable = PageRequest.of(page, size)
            val contractPage = customerMapService.listCustomerMap(paramMap, pageable)

            val headers = HttpHeaders()
            headers.add(HEADER_PAGINATION_TOTAL_COUNT, contractPage.totalElements.toString())
            headers.add(HEADER_PAGINATION_PAGE_COUNT, contractPage.totalPages.toString())
            ResponseEntity(contractPage.content, headers, HttpStatus.OK)
        } catch (e: Exception) {
            ResponseEntity(
                ErrorResponse(
                    ErrorCodes.INVALID_REQUEST_ERROR, e.message, e.formatMessage()
                ), HttpStatus.BAD_REQUEST
            )
        }

    }

}