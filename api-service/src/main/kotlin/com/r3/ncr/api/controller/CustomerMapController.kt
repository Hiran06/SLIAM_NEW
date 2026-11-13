package com.r3.ncr.api.controller

import com.r3.ncr.api.dto.CustomerMapDto
import com.r3.ncr.api.dto.ErrorCodes
import com.r3.ncr.api.dto.ErrorResponse
import com.r3.ncr.api.exception.*
import com.r3.ncr.api.exception.ExceptionMessages.Companion.CUSTOMER_MAP_NOT_FOUND
import com.r3.ncr.api.exception.ExceptionMessages.Companion.DUPLICATE_CUSTOMER_MAP
import com.r3.ncr.api.exception.ExceptionMessages.Companion.INTERNAL_ERROR
import com.r3.ncr.api.exception.ExceptionMessages.Companion.SERVICE_TYPE_MISSING
import com.r3.ncr.api.exception.ExceptionMessages.Companion.UPLOAD_IN_PROGRESS
import com.r3.ncr.api.extensions.HEADER_PAGINATION_PAGE_COUNT
import com.r3.ncr.api.extensions.HEADER_PAGINATION_TOTAL_COUNT
import com.r3.ncr.api.extensions.formatMessage
import com.r3.ncr.api.model.enum.SortOrder
import com.r3.ncr.api.service.CustomerMapService
import org.slf4j.Logger
import org.slf4j.LoggerFactory
import org.springframework.core.io.ByteArrayResource
import org.springframework.data.domain.PageRequest
import org.springframework.data.domain.Pageable
import org.springframework.data.domain.Sort
import org.springframework.http.HttpHeaders
import org.springframework.http.HttpStatus
import org.springframework.http.MediaType
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.*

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
        logger.info("Getting customer map list")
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
            logger.error(e.formatMessage())
            ResponseEntity(
                ErrorResponse(
                    ErrorCodes.INVALID_REQUEST_ERROR, INTERNAL_ERROR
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
            logger.error(e.formatMessage())
            ResponseEntity(
                ErrorResponse(
                    ErrorCodes.INVALID_REQUEST_ERROR, INTERNAL_ERROR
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
        } catch (re: RecordValidationFailedException){
            ResponseEntity(
                ErrorResponse(
                    ErrorCodes.INVALID_REQUEST_ERROR,
                    re.message
                ), HttpStatus.BAD_REQUEST
            )
        }
        catch (se: ServiceTypeMissingException) {
            ResponseEntity(
                ErrorResponse(
                    ErrorCodes.INVALID_REQUEST_ERROR,
                    SERVICE_TYPE_MISSING.buildErrorMessage(listOf(se.serviceType, se.serviceNumber))
                ), HttpStatus.BAD_REQUEST
            )
        } catch (de: DuplicateCustomerMapException){
            ResponseEntity(
                ErrorResponse(
                    ErrorCodes.INVALID_REQUEST_ERROR,
                    DUPLICATE_CUSTOMER_MAP.buildErrorMessage(listOf(de.customerNbr, de.assetClass, de.productId, de.serviceNumber))
                ), HttpStatus.BAD_REQUEST
            )
        } catch (e: Exception) {
            logger.error(e.formatMessage())
            ResponseEntity(
                ErrorResponse(
                    ErrorCodes.INVALID_REQUEST_ERROR, INTERNAL_ERROR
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
        } catch (re: RecordValidationFailedException){
            ResponseEntity(
                ErrorResponse(
                    ErrorCodes.INVALID_REQUEST_ERROR,
                    re.message
                ), HttpStatus.BAD_REQUEST
            )
        }
        catch (se: ServiceTypeMissingException) {
            ResponseEntity(
                ErrorResponse(
                    ErrorCodes.INVALID_REQUEST_ERROR,
                    SERVICE_TYPE_MISSING.buildErrorMessage(listOf(se.serviceType, se.serviceNumber))
                ), HttpStatus.BAD_REQUEST
            )
        } catch (de: DuplicateCustomerMapException){
            ResponseEntity(
                ErrorResponse(
                    ErrorCodes.INVALID_REQUEST_ERROR,
                    DUPLICATE_CUSTOMER_MAP.buildErrorMessage(listOf(de.customerNbr, de.assetClass, de.productId, de.serviceNumber))
                ), HttpStatus.BAD_REQUEST
            )
        } catch (ce: CustomerMapNotFoundException){
            ResponseEntity(
                ErrorResponse(
                    ErrorCodes.INVALID_REQUEST_ERROR,
                    CUSTOMER_MAP_NOT_FOUND.buildErrorMessage(listOf(ce.id?:""))
                ), HttpStatus.BAD_REQUEST
            )
        } catch (e: Exception) {
            logger.error(e.formatMessage())
            ResponseEntity(
                ErrorResponse(
                    ErrorCodes.INVALID_REQUEST_ERROR, INTERNAL_ERROR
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
        } catch (ce: CustomerMapNotFoundException){
            ResponseEntity(
                ErrorResponse(
                    ErrorCodes.INVALID_REQUEST_ERROR,
                    CUSTOMER_MAP_NOT_FOUND.buildErrorMessage(listOf(ce.id?:""))
                ), HttpStatus.BAD_REQUEST
            )
        } catch (e: Exception) {
            logger.error(e.formatMessage())
            ResponseEntity(
                ErrorResponse(
                    ErrorCodes.INVALID_REQUEST_ERROR, INTERNAL_ERROR
                ), HttpStatus.BAD_REQUEST
            )
        }
    }

    @PostMapping("/sync")
    fun syncAutomationRules(): ResponseEntity<Any?> {
        logger.info("Triggering automation rules sync")
        return try {
            if (customerMapService.isSyncRunning()) {
                throw SystemBusyException(UPLOAD_IN_PROGRESS)
            }
            customerMapService.triggerAutomationRulesSync()
            ResponseEntity(null, HttpStatus.OK)
        } catch (se: SystemBusyException) {
            logger.error(se.formatMessage())
            ResponseEntity(
                ErrorResponse(
                    ErrorCodes.SYSTEM_BUSY, se.message
                ), HttpStatus.TOO_MANY_REQUESTS
            )
        } catch (e: Exception) {
            logger.error(e.formatMessage())
            ResponseEntity(
                ErrorResponse(
                    ErrorCodes.INVALID_REQUEST_ERROR, INTERNAL_ERROR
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
            logger.error(e.formatMessage())
            ResponseEntity(
                ErrorResponse(
                    ErrorCodes.INVALID_REQUEST_ERROR, INTERNAL_ERROR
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
            logger.error(e.formatMessage())
            ResponseEntity(
                ErrorResponse(
                    ErrorCodes.INVALID_REQUEST_ERROR, INTERNAL_ERROR
                ), HttpStatus.BAD_REQUEST
            )
        }
    }
}