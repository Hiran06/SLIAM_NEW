package com.r3.ncr.api.controller

import com.r3.ncr.api.dto.CustomerMapDto
import com.r3.ncr.api.dto.ErrorCodes
import com.r3.ncr.api.dto.ErrorResponse
import com.r3.ncr.api.dto.filter.CustomerRequestFilter
import com.r3.ncr.api.dto.toCustomerDto
import com.r3.ncr.api.extensions.HEADER_PAGINATION_PAGE_COUNT
import com.r3.ncr.api.extensions.HEADER_PAGINATION_TOTAL_COUNT
import com.r3.ncr.api.extensions.formatMessage
import com.r3.ncr.api.model.enum.SortOrder
import com.r3.ncr.api.service.CustomerMapService
import com.r3.ncr.api.service.CustomerService
import org.slf4j.Logger
import org.slf4j.LoggerFactory
import org.springframework.core.io.ByteArrayResource
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.data.domain.PageRequest
import org.springframework.data.domain.Pageable
import org.springframework.data.domain.Sort
import org.springframework.http.HttpHeaders
import org.springframework.http.HttpStatus
import org.springframework.http.MediaType
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RequestBody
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
        @RequestParam(required = false) hasProductId: String?,
        @RequestParam(defaultValue = "0") page: Int,
        @RequestParam(defaultValue = "50") size: Int,
        @RequestParam(defaultValue = "updatedAt") sortBy: String,
        @RequestParam(defaultValue = "asc") sortOrder : String
    ): ResponseEntity<Any?> {
        logger.info("getting customer map list")
        return try {
            val sort = if(sortOrder == SortOrder.ASCENDING.value){
                Sort.by(sortBy).ascending()
            }else{
                Sort.by(sortBy).descending()
            }
            val pageable: Pageable = PageRequest.of(page, size, sort)
            if (hasProductId != null) paramMap["hasProductId"] = hasProductId

            val cMapPage = customerMapService.listCustomerMap(paramMap, pageable)

            val headers = HttpHeaders()
            headers.add(HEADER_PAGINATION_TOTAL_COUNT, cMapPage.totalElements.toString())
            headers.add(HEADER_PAGINATION_PAGE_COUNT, cMapPage.totalPages.toString())
            ResponseEntity(cMapPage.content, headers, HttpStatus.OK)
        } catch (e: Exception) {
            ResponseEntity(
                ErrorResponse(
                    ErrorCodes.INVALID_REQUEST_ERROR, e.message, e.formatMessage()
                ), HttpStatus.BAD_REQUEST
            )
        }
    }


    @GetMapping("/export")
    fun exportCustomerMap(
        @RequestParam paramMap: MutableMap<String, String>,
        @RequestParam(defaultValue = "updatedAt") sortBy: String,
        @RequestParam(defaultValue = "asc") sortOrder : String
    ): ResponseEntity<Any?> {
        logger.info("getting customer map list")
        return try {
            val sort = if(sortOrder == SortOrder.ASCENDING.value){
                Sort.by(sortBy).ascending()
            }else{
                Sort.by(sortBy).descending()
            }
            val cMapExport = customerMapService.exportCustomerMap(paramMap, sort)
            val resource = ByteArrayResource(cMapExport.toByteArray())

            ResponseEntity.ok().contentType(MediaType.APPLICATION_OCTET_STREAM)
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=CustomerMap.csv")
                .contentType(MediaType.parseMediaType("application/csv"))
                .body(resource)
        } catch (e: Exception) {
            ResponseEntity(
                ErrorResponse(
                    ErrorCodes.INVALID_REQUEST_ERROR, e.message, e.formatMessage()
                ), HttpStatus.BAD_REQUEST
            )
        }
    }

    @PostMapping()
    fun createCustomerMaps(@RequestBody customerMaps: List<CustomerMapDto>): ResponseEntity<Any?> {
        logger.info("Creating new customer maps")
        return try {
            val created = customerMapService.createCustomerMaps(customerMaps)
            ResponseEntity(created, HttpStatus.CREATED)
        } catch (e: Exception) {
            ResponseEntity(
                ErrorResponse(
                    ErrorCodes.INVALID_REQUEST_ERROR, e.message, e.formatMessage()
                ), HttpStatus.BAD_REQUEST
            )
        }
    }

    @PutMapping()
    fun updateCustomerMaps(
        @RequestBody customerMaps: List<CustomerMapDto>
    ): ResponseEntity<Any?> {
        logger.info("Updating existing customer maps")
        return try {
            val updated = customerMapService.updateCustomerMaps(customerMaps)
            ResponseEntity(updated, HttpStatus.OK)
        } catch (e: Exception) {
            ResponseEntity(
                ErrorResponse(
                    ErrorCodes.INVALID_REQUEST_ERROR, e.message, e.formatMessage()
                ), HttpStatus.BAD_REQUEST
            )
        }
    }

    @DeleteMapping()
    fun deleteCustomerMaps(@RequestBody customerMaps: List<CustomerMapDto>): ResponseEntity<Any?> {
        logger.info("Deleting provided customer maps")
        return try {
            customerMapService.deleteCustomerMaps(customerMaps)
            ResponseEntity(null, HttpStatus.NO_CONTENT)
        } catch (e: Exception) {
            ResponseEntity(
                ErrorResponse(
                    ErrorCodes.INVALID_REQUEST_ERROR, e.message, e.formatMessage()
                ), HttpStatus.BAD_REQUEST
            )
        }
    }

    @PostMapping("/sync")
    fun syncAutomationRules(): ResponseEntity<Any?> {
        logger.info("Triggering automation rules sync")
        return try {
            customerMapService.triggerAutomationRulesSync()
            ResponseEntity(null, HttpStatus.OK)
        } catch (e: Exception) {
            ResponseEntity(
                ErrorResponse(
                    ErrorCodes.INVALID_REQUEST_ERROR, e.message, e.formatMessage()
                ), HttpStatus.BAD_REQUEST
            )
        }
    }

    @GetMapping("/lookup-data")
    fun getLookupData(): ResponseEntity<Any?> {
        logger.info("Fetching lookup data for customer map")
        return try {
            val lookupData = customerMapService.getLookupData()
            ResponseEntity(lookupData, HttpStatus.OK)
        } catch (e: Exception) {
            ResponseEntity(
                ErrorResponse(
                    ErrorCodes.INVALID_REQUEST_ERROR, e.message, e.formatMessage()
                ), HttpStatus.BAD_REQUEST
            )
        }
    }

    @GetMapping("/lookup-data/{serviceNbr}")
    fun getServiceLookupData(@PathVariable serviceNbr: String): ResponseEntity<Any?> {
        logger.info("Fetching lookup data for service number $serviceNbr")
        return try {
            val lookupData = customerMapService.getServiceLookupData(serviceNbr)
            ResponseEntity(lookupData, HttpStatus.OK)
        } catch (e: Exception) {
            ResponseEntity(
                ErrorResponse(
                    ErrorCodes.INVALID_REQUEST_ERROR, e.message, e.formatMessage()
                ), HttpStatus.BAD_REQUEST
            )
        }
    }
}