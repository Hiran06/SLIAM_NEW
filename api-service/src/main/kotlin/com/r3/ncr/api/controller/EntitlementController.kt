package com.r3.ncr.api.controller

import com.r3.ncr.api.dto.*
import com.r3.ncr.api.extensions.getName
import com.r3.ncr.api.service.EntitlementService
import org.slf4j.Logger
import org.slf4j.LoggerFactory
import org.springframework.dao.DataIntegrityViolationException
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
    //@PreAuthorize("hasAnyAuthority('ncr-client', 'ncr-admin')")
    fun createService(
        principal: Principal?,
        @RequestBody entitlementDto: EntitlementDto
    ): ResponseEntity<Any?> {
        return try {
            val contractServiceId = entitlementService.createService(entitlementDto.toModel(principal.getName()))
            ResponseEntity(
                entitlementService.getServiceById(contractServiceId).toServiceDto(),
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
    //@PreAuthorize("hasAnyAuthority('ncr-client', 'ncr-admin')")
    fun listActiveService(): ResponseEntity<Any?> {
        logger.info("getting active service list")
        return try {
            val contractServiceList = entitlementService.listService()
            ResponseEntity(contractServiceList.map { it.toServiceDto() }.toMutableList(), HttpStatus.OK)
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
    //@PreAuthorize("hasAnyAuthority('ncr-client', 'ncr-admin')")
    fun getServiceById(@PathVariable serviceId: String): ResponseEntity<Any?> {
        logger.info("getting active service list")
        return try {
            val service = entitlementService.getServiceById(serviceId)
            ResponseEntity(service.toServiceDto(), HttpStatus.OK)
        } catch (e: Exception) {
            ResponseEntity(
                ErrorResponse(
                    ErrorCodes.INVALID_REQUEST_ERROR, e.message,
                    (" Cause: " +  e.cause + " " + e.cause?.cause) ?: e.message
                ), HttpStatus.BAD_REQUEST
            )
        }
    }

    @GetMapping("/findByContract")
    //@PreAuthorize("hasAnyAuthority('ncr-client', 'ncr-admin')")
    fun getServiceByContract(@RequestParam contractId: String): ResponseEntity<Any?> {
        logger.info("getting active service by Contract")
        return try {
            val serviceList = entitlementService.findServiceByContract(contractId)
            ResponseEntity(serviceList.map { it.toServiceDto() }.toMutableList(), HttpStatus.OK)
        } catch (e: Exception) {
            ResponseEntity(
                ErrorResponse(
                    ErrorCodes.INVALID_REQUEST_ERROR, e.message,
                    (" Cause: " +  e.cause + " " + e.cause?.cause) ?: e.message
                ), HttpStatus.BAD_REQUEST
            )
        }
    }

    @GetMapping("/findByAsset")
    //@PreAuthorize("hasAnyAuthority('ncr-client', 'ncr-admin')")
    fun getServiceByAsset(@RequestParam assetId: String): ResponseEntity<Any?> {
        logger.info("getting active service by Asset")
        return try {
            val serviceList = entitlementService.findServiceByAsset(assetId)
            ResponseEntity(serviceList.map { it.toServiceDto() }.toMutableList(), HttpStatus.OK)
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
    //@PreAuthorize("hasAnyAuthority('ncr-client', 'ncr-admin')")
    fun updateServices(
        principal: Principal?,
        @PathVariable serviceId: String,
        @RequestBody entitlementDto: EntitlementDto
    ): ResponseEntity<Any?> {
        logger.info("Updating service by id $serviceId")
        return try {
            val contractService =
                entitlementService.updateService(serviceId, entitlementDto.toModel(principal.getName()))
            ResponseEntity(contractService.toServiceDto(), HttpStatus.OK)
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
    //@PreAuthorize("hasAnyAuthority('ncr-client', 'ncr-admin')")
    fun deleteContractServiceById(principal: Principal?, @PathVariable serviceId: String): ResponseEntity<Any> {
        logger.info("Deleting service by id $serviceId")
        return try {
            entitlementService.deleteService(serviceId)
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
