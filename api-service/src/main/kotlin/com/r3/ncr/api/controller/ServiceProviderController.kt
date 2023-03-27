package com.r3.ncr.api.controller

import com.r3.ncr.api.config.UserGroup
import com.r3.ncr.api.dto.*
import com.r3.ncr.api.extensions.getName
import com.r3.ncr.api.service.ServiceProviderService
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
import java.lang.IllegalStateException
import java.security.Principal

@RestController
@RequestMapping("/service-providers")
class ServiceProviderController(private var serviceProviderService: ServiceProviderService, private var userService: KeycloakManagementService) {

    private val logger: Logger = LoggerFactory.getLogger(ServiceProviderController::class.java)

    @PostMapping
    //@PreAuthorize("hasAnyAuthority('ncr-client', 'ncr-admin')")
    fun createServiceProvider(principal: Principal?, @RequestBody serviceProviderDto: ServiceProviderDto): ResponseEntity<Any?> {
        return try {
            val serviceProviderId = serviceProviderService.createServiceProvider(serviceProviderDto.toModel(principal.getName()))
            serviceProviderId.let{
                userService.createSubGroup(serviceProviderDto.providerNbr!!, serviceProviderDto.providerName, UserGroup.NCR_CLIENT_GROUP.groupName)
            }
            ResponseEntity(serviceProviderService.getServiceProviderById(serviceProviderId).toServiceProviderDto(), HttpStatus.OK)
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
    //@PreAuthorize("hasAnyAuthority('ncr-client', 'ncr-admin')")
    fun listActiveServiceProvider(
        @RequestParam(defaultValue = "0") page: Int,
        @RequestParam(defaultValue = "50") size: Int
    ): ResponseEntity<Any?> {
        logger.info("getting active provider list")
        return try {
            val pageable: Pageable = PageRequest.of(page, size)
            val serviceProviderPage = serviceProviderService.listActiveServiceProvider(pageable)

            val headers = HttpHeaders()
            headers.add("X-Total-Count", serviceProviderPage.totalElements.toString())
            headers.add("X-PAGE-Count", serviceProviderPage.totalPages.toString())
            ResponseEntity(serviceProviderPage.content.map { it.toServiceProviderDto() }.toMutableList(), HttpStatus.OK)
        } catch (e: DataIntegrityViolationException) {
            ResponseEntity(
                ErrorResponse(
                    ErrorCodes.RECORD_NOT_FOUND_ERROR, e.message,
                    (" Cause: " + e.cause + " "+e.cause?.cause) ?: e.message
                ), HttpStatus.NOT_FOUND
            )
        }
    }

    @GetMapping("/{serviceProviderId}")
    //@PreAuthorize("hasAnyAuthority('ncr-client', 'ncr-admin')")
    fun getServiceProviderById(@PathVariable serviceProviderId: String): ResponseEntity<Any?> {
        logger.info("getting serviceProvider by id $serviceProviderId")
        return try {
            val serviceProvider = serviceProviderService.getServiceProviderById(serviceProviderId)
            ResponseEntity(serviceProvider.toServiceProviderDto(), HttpStatus.OK)
        } catch (e: Exception) {
            ResponseEntity(
                ErrorResponse(
                    ErrorCodes.RECORD_NOT_FOUND_ERROR, e.message,
                    (" Cause: " + e.cause + " "+e.cause?.cause) ?: e.message
                ), HttpStatus.NOT_FOUND
            )
        }
    }

    @PutMapping("/{serviceProviderId}")
    fun updateServiceProvider(@PathVariable serviceProviderId: String, @RequestBody serviceProviderDto: ServiceProviderDto): ResponseEntity<Any?> {
        logger.info("Updating serviceProvider by id $serviceProviderId")
        return try {
            val serviceProvider = serviceProviderService.updateServiceProvider(serviceProviderId, serviceProviderDto.toModel("0"))
            ResponseEntity(serviceProvider.toServiceProviderDto(), HttpStatus.OK)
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

    @DeleteMapping("/{serviceProviderId}")
    fun deleteServiceProviderById(@PathVariable serviceProviderId: String): ResponseEntity<Any> {
        logger.info("Deleting serviceProvider by id $serviceProviderId")
        return try {
            serviceProviderService.deleteServiceProvider(serviceProviderId)
            ResponseEntity("ServiceProvider deleted by id $serviceProviderId", HttpStatus.OK)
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
