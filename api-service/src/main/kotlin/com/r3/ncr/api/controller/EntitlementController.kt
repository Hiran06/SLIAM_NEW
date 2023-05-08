package com.r3.ncr.api.controller

import com.r3.ncr.api.dto.*
import com.r3.ncr.api.extensions.getName
import com.r3.ncr.api.service.EntitlementService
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
import java.util.*

@RestController
@RequestMapping("/services")
class EntitlementController(private var entitlementService: EntitlementService) {

    private val logger: Logger = LoggerFactory.getLogger(EntitlementController::class.java)

    @PostMapping
    fun createService(
        principal: Principal?,
        @RequestBody entitlementDto: EntitlementDto
    ): ResponseEntity<Any?> {
        return try {
            val contractServiceId = entitlementService.createEntitlement(entitlementDto.toModel(principal.getName()))
            ResponseEntity(
                entitlementService.getEntitlementById(contractServiceId).toEntitlementDto(),
                HttpStatus.OK
            )
        } catch (e: DataIntegrityViolationException) {
            ResponseEntity(
                ErrorResponse(
                    ErrorCodes.DUPLICATE_RECORD_ERROR, e.message,
                    (" Cause: " +  e.cause + " " + e.cause?.cause) ?: e.message
                ), HttpStatus.INTERNAL_SERVER_ERROR
            )
        } catch (e: Exception) {
            ResponseEntity(
                ErrorResponse(
                    ErrorCodes.UNEXPECTED_SERVER_ERROR, e.message,
                    (" Cause: " +  e.cause + " " + e.cause?.cause) ?: e.message
                ), HttpStatus.INTERNAL_SERVER_ERROR
            )
        }
    }

    @GetMapping
    fun listActiveEntitlement(@RequestParam paramMap: Map<String, String>,
                              @RequestParam(defaultValue = "0") page: Int,
                              @RequestParam(defaultValue = "50") size: Int): ResponseEntity<Any?> {
        logger.info("getting active service list")
        return try {
            val pageable: Pageable = PageRequest.of(page, size)
            val servicePage = entitlementService.listEntitlement(paramMap, pageable)

            val headers = HttpHeaders()
            headers.add("X-Total-Count", servicePage.totalElements.toString())
            headers.add("X-PAGE-Count", servicePage.totalPages.toString())

            ResponseEntity(servicePage.content.map { it.toEntitlementDto() }.toMutableList(), HttpStatus.OK)
        } catch (e: Exception) {
            ResponseEntity(
                ErrorResponse(
                    ErrorCodes.INVALID_REQUEST_ERROR, e.message,
                    (" Cause: " +  e.cause + " " + e.cause?.cause) ?: e.message
                ), HttpStatus.BAD_REQUEST
            )
        }
    }

    @GetMapping("/{serviceId}")
    fun getServiceById(@PathVariable serviceId: String): ResponseEntity<Any?> {
        logger.info("getting active service list")
        return try {
            val service = entitlementService.getEntitlementById(serviceId)
            ResponseEntity(service.toEntitlementDto(), HttpStatus.OK)
        } catch (e: Exception) {
            ResponseEntity(
                ErrorResponse(
                    ErrorCodes.INVALID_REQUEST_ERROR, e.message,
                    (" Cause: " +  e.cause + " " + e.cause?.cause) ?: e.message
                ), HttpStatus.BAD_REQUEST
            )
        }
    }


    @PutMapping("/{serviceId}")
    fun updateServices(
        principal: Principal?,
        @PathVariable serviceId: String,
        @RequestBody entitlementDto: EntitlementDto
    ): ResponseEntity<Any?> {
        logger.info("Updating service by id $serviceId")
        return try {
            val contractService =
                entitlementService.updateEntitlement(serviceId, entitlementDto.toModel(principal.getName()))
            ResponseEntity(contractService.toEntitlementDto(), HttpStatus.OK)
        } catch (ex: Exception) {
            when (ex) {
                is IllegalAccessException, is IllegalStateException, is JpaObjectRetrievalFailureException -> {
                    ResponseEntity(
                        ErrorResponse(ErrorCodes.RECORD_NOT_FOUND_ERROR, ex.message, " Cause: " +  ex.cause + " " + ex.cause?.cause),
                        HttpStatus.NOT_FOUND
                    )
                }

                else -> ResponseEntity(
                    ErrorResponse(
                        ErrorCodes.INVALID_REQUEST_ERROR,
                        ex.message,
                        " Cause: " +  ex.cause + " " + ex.cause?.cause
                    ), HttpStatus.BAD_REQUEST
                )
            }
        }
    }

    @DeleteMapping("/{serviceId}")
    fun deleteContractServiceById(principal: Principal?, @PathVariable serviceId: String): ResponseEntity<Any> {
        logger.info("Deleting service by id $serviceId")
        return try {
            entitlementService.deleteEntitlement(serviceId)
            ResponseEntity("Contract Service deleted by id $serviceId", HttpStatus.OK)
        } catch (ex: Exception) {
            when (ex) {
                is IllegalAccessException, is IllegalStateException, is JpaObjectRetrievalFailureException -> {
                    ResponseEntity(
                        ErrorResponse(ErrorCodes.RECORD_NOT_FOUND_ERROR, ex.message, " Cause: " +  ex.cause + " " + ex.cause?.cause),
                        HttpStatus.NOT_FOUND
                    )
                }

                else -> ResponseEntity(
                    ErrorResponse(
                        ErrorCodes.INVALID_REQUEST_ERROR,
                        ex.message,
                        " Cause: " +  ex.cause + " " + ex.cause?.cause
                    ), HttpStatus.BAD_REQUEST
                )
            }
        }
    }

}
