package com.r3.ncr.api.controller

import com.r3.ncr.api.dto.*
import com.r3.ncr.api.extensions.getName
import com.r3.ncr.api.extensions.isCustomerUser
import com.r3.ncr.api.service.KeycloakManagementService
import com.r3.ncr.api.service.SiteService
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
import java.util.UUID

@RestController
@RequestMapping("/sites")
class SiteController(private var siteService: SiteService,
                     private var userService: KeycloakManagementService
) {

    private val logger: Logger = LoggerFactory.getLogger(SiteController::class.java)

    @PostMapping
    //@PreAuthorize("hasAnyAuthority('ncr-client', 'ncr-admin')")
    fun createSite(principal: Principal?, @RequestBody siteDto: SiteDto): ResponseEntity<Any?> {
        return try {
            val customerId = if(isCustomerUser()){
                userService.getAuthenticCustomerId()!!
            }else{
                siteDto.customer?.id
            }

            val siteId = siteService.createSite(siteDto.toModel(principal.getName(), customerId!!))
            ResponseEntity(siteService.getSiteById(siteId).toSiteDto(), HttpStatus.OK)
        } catch (e: DataIntegrityViolationException) {
            ResponseEntity(
                ErrorResponse(
                    ErrorCodes.DUPLICATE_RECORD_ERROR, e.message,
                    (" Cause: " +  e.cause + " " + e.cause?.cause) ?: e.message
                ), HttpStatus.INTERNAL_SERVER_ERROR
            )
        }
    }

    @GetMapping
    //@PreAuthorize("hasAnyAuthority('ncr-client', 'ncr-admin')")
    fun listActiveSite(@RequestParam paramMap: MutableMap<String, String>,
                       @RequestParam(defaultValue = "0") page: Int,
                       @RequestParam(defaultValue = "50") size: Int): ResponseEntity<Any?> {
        logger.info("Getting active site list")
        return try {
            val pageable: Pageable = PageRequest.of(page, size)

            if(isCustomerUser()){
                paramMap["customerId"] = userService.getAuthenticCustomerId()!!
            }

            val sitePage = siteService.listActiveSite(paramMap, pageable)

            val headers = HttpHeaders()
            headers.add("X-Total-Count", sitePage.totalElements.toString())
            headers.add("X-PAGE-Count", sitePage.totalPages.toString())
            ResponseEntity(sitePage.content.map { it.toSiteDto() }.toMutableList(), headers, HttpStatus.OK)
        } catch (e: Exception) {
            ResponseEntity(
                ErrorResponse(
                    ErrorCodes.INVALID_REQUEST_ERROR, e.message,
                    (" Cause: " +  e.cause + " " + e.cause?.cause) ?: e.message
                ), HttpStatus.BAD_REQUEST
            )
        }
    }

    @GetMapping("/findByCustomer")
    //@PreAuthorize("hasAnyAuthority('ncr-client', 'ncr-admin')")
    fun findSiteByCustomerId(@RequestParam customer: String): ResponseEntity<Any?> {
        logger.info("getting active site list belonging to customer")
        return try {
            val siteList = siteService.findSitesByCustomerId(customer)
            ResponseEntity(siteList.map { it.toSiteDto() }.toMutableList(), HttpStatus.OK)
        } catch (e: Exception) {
            ResponseEntity(
                ErrorResponse(
                    ErrorCodes.INVALID_REQUEST_ERROR, e.message,
                    (" Cause: " +  e.cause + " " + e.cause?.cause) ?: e.message
                ), HttpStatus.BAD_REQUEST
            )
        }
    }

    @GetMapping("/{siteId}")
    //@PreAuthorize("hasAnyAuthority('ncr-client', 'ncr-admin')")
    fun getSiteById(@PathVariable siteId: String): ResponseEntity<Any?> {
        logger.info("getting site by id $siteId")
        return try {
            val site = siteService.getSiteById(siteId)
            ResponseEntity(site.toSiteDto(), HttpStatus.OK)
        } catch (e: Exception) {
            ResponseEntity(
                ErrorResponse(
                    ErrorCodes.RECORD_NOT_FOUND_ERROR, e.message,
                    (" Cause: " +  e.cause + " " + e.cause?.cause) ?: e.message
                ), HttpStatus.NOT_FOUND
            )
        }
    }

    @PutMapping("/{siteId}")
    //@PreAuthorize("hasAnyAuthority('ncr-client', 'ncr-admin')")
    fun updateSite(
        principal: Principal?,
        @PathVariable siteId: String,
        @RequestBody siteDto: SiteDto
    ): ResponseEntity<Any?> {
        logger.info("Updating site by id $siteId")
        return try {
            val customerId = if(isCustomerUser()){
                userService.getAuthenticCustomerId()!!
            }else{
                siteDto.customer?.id
            }
            val site = siteService.updateSite(siteId, siteDto.toModel(principal.getName(), customerId!!))
            ResponseEntity(site.toSiteDto(), HttpStatus.OK)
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

    @DeleteMapping("/{siteId}")
    //@PreAuthorize("hasAnyAuthority('ncr-client', 'ncr-admin')")
    fun deleteSiteById(principal: Principal?, @PathVariable siteId: String): ResponseEntity<Any> {
        logger.info("Deleting site by id $siteId")
        return try {
            siteService.deleteSite(siteId)
            ResponseEntity("Site deleted by id $siteId", HttpStatus.OK)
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
