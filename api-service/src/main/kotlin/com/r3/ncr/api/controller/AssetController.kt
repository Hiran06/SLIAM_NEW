package com.r3.ncr.api.controller

import com.r3.ncr.api.dto.*
import com.r3.ncr.api.dto.filter.AssetRequestFilter
import com.r3.ncr.api.exception.SiteNotExistException
import com.r3.ncr.api.extensions.getName
import com.r3.ncr.api.service.AssetService
import com.r3.ncr.api.service.ServiceService
import com.r3.ncr.api.service.SiteService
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
import org.springframework.web.bind.annotation.*
import java.security.Principal

@RestController
@RequestMapping("/assets")
class AssetController(
    private val assetService: AssetService,
    private val siteService: SiteService,
    private var serviceService: ServiceService
) {

    private val logger: Logger = LoggerFactory.getLogger(AssetController::class.java)

    @PostMapping
    //@PreAuthorize("hasRole('ncr-client')")
    public fun createAsset(principal: Principal?, @RequestBody assetDto: AssetDto): ResponseEntity<Any?> {
        return try {
            //TODO:: If User is Customer then mark the Asset status as Pending for Approval
            if(assetDto.site != null && assetDto.customer != null && assetDto.site.id != null
                && !siteService.isValidCustomerSite(assetDto.site.id!!, assetDto.customer.id!!)){
                    throw SiteNotExistException("Not a valid customer site: "+assetDto.site.id)
            }

            val assetId = assetService.createAsset(assetDto, principal.getName())

            assetDto.services?.forEach {
                serviceService.createService(it.toModelAssetService(principal.getName(), assetId))
            }

            ResponseEntity(assetService.getAssetById(assetId).toAssetDto(), HttpStatus.OK)
        } catch (e: DataIntegrityViolationException) {
            ResponseEntity(
                ErrorResponse(
                    ErrorCodes.DUPLICATE_RECORD_ERROR, e.message,
                    (" Cause: " + e.cause + " "+e.cause?.cause) ?: e.message
                ), HttpStatus.INTERNAL_SERVER_ERROR
            )
        } catch (e: Exception) {
            ResponseEntity(
                ErrorResponse(
                    ErrorCodes.INVALID_REQUEST_ERROR, e.message,
                    (" Cause: " + e.cause + " "+e.cause?.cause) ?: e.message
                ), HttpStatus.BAD_REQUEST
            )
        }
    }

    @GetMapping
    //@PreAuthorize("hasAnyAuthority('ncr-client', 'ncr-admin')")
    fun getAllActiveAsset(
        @RequestParam customerId: String?,
        @RequestParam status: String?,
        @RequestParam contractId: String?,
        @RequestParam(defaultValue = "0") page: Int,
        @RequestParam(defaultValue = "50") size: Int
    ): ResponseEntity<Any?> {
        logger.info("getting active asset list")
        return try {
            val pageable: Pageable = PageRequest.of(page, size)
            val assetPage = assetService.listActiveAsset(AssetRequestFilter(status?.let { AssetStatus.valueOf(it) }, contractId, customerId), pageable)

            val headers = HttpHeaders()
            headers.add("X-Total-Count", assetPage.totalElements.toString())
            headers.add("X-PAGE-Count", assetPage.totalPages.toString())
            ResponseEntity(assetPage.content.map { it.toAssetDto() }.toMutableList(), headers, HttpStatus.OK)
        } catch (e: Exception) {
            ResponseEntity(
                ErrorResponse(
                    ErrorCodes.UNEXPECTED_SERVER_ERROR, e.message,
                    (" Cause: " + e.cause + " "+e.cause?.cause) ?: e.message
                ), HttpStatus.INTERNAL_SERVER_ERROR
            )
        }
    }

    @GetMapping("/findByCustomer")
    //@PreAuthorize("hasAnyAuthority('ncr-client', 'ncr-admin')")
    fun getAllByCustomer(
        @RequestParam customerId: String,
        @RequestParam(defaultValue = "0") page: Int,
        @RequestParam(defaultValue = "50") size: Int
    ): ResponseEntity<Any?> {
        logger.info("getting active asset list of Customer: $customerId")
        return try {
            //TODO:: get Customer Id implicitly using header/principal info
            val pageable: Pageable = PageRequest.of(page, size)
            val assetPage = assetService.listAssetByCustomerId(customerId, pageable)

            val headers = HttpHeaders()
            headers.add("X-Total-Count", assetPage.totalElements.toString())
            headers.add("X-PAGE-Count", assetPage.totalPages.toString())
            ResponseEntity(assetPage.content.map { it.toAssetDto() }.toMutableList(), headers, HttpStatus.OK)
        } catch (e: Exception) {
            ResponseEntity(
                ErrorResponse(
                    ErrorCodes.UNEXPECTED_SERVER_ERROR, e.message,
                    (" Cause: " + e.cause + " "+e.cause?.cause) ?: e.message
                ), HttpStatus.INTERNAL_SERVER_ERROR
            )
        }
    }

    /*
    @GetMapping("/findByContract")
    @PreAuthorize("hasAnyAuthority('ncr-client', 'ncr-admin')")
    fun findAssetByContract(@RequestParam contract: String): ResponseEntity<Any?> {
        logger.info("getting active asset list belonging to Contract")
        return try {
            val assetList = assetService.getAssetByContractId(contract)
            ResponseEntity(assetList.map { it.toAssetDto() }.toMutableList(), HttpStatus.OK)
        } catch (e: Exception) {
            ResponseEntity(
                ErrorResponse(
                    ErrorCodes.UNEXPECTED_SERVER_ERROR, e.message,
                    (" Cause: " + e.cause + " "+e.cause?.cause) ?: e.message
                ), HttpStatus.INTERNAL_SERVER_ERROR
            )
        }
    }*/

    @GetMapping("/{assetId}")
    //@PreAuthorize("hasAnyAuthority('ncr-client', 'ncr-admin')")
    fun getAssetById(@PathVariable assetId: String): ResponseEntity<Any?> {
        logger.info("getting asset by id $assetId")
        return try {
            val asset = assetService.getAssetById(assetId)
            ResponseEntity(asset.toAssetDto(), HttpStatus.OK)
        } catch (e: Exception) {
            ResponseEntity(
                ErrorResponse(
                    ErrorCodes.RECORD_NOT_FOUND_ERROR, e.message,
                    (" Cause: " + e.cause + " "+e.cause?.cause) ?: e.message
                ), HttpStatus.NOT_FOUND
            )
        }
    }

    /*@GetMapping("/findByStatus")
    //@PreAuthorize("hasAuthority('customer_user')")
    fun getAllByStatus(
        @RequestParam customerId: String,
        @RequestParam status: String,
        @RequestParam(defaultValue = "0") page: Int,
        @RequestParam(defaultValue = "50") size: Int
    ): ResponseEntity<Any?> {
        logger.info("getting active asset list of Customer: $customerId")
        return try {
            //TODO:: get Customer Id implicitly using header/principal info & fetch based on one or more status
            val pageable: Pageable = PageRequest.of(page, size)
            val assetPage = assetService.listAssetByCustomerId(customerId, pageable)

            val headers = HttpHeaders()
            headers.add("X-Total-Count", assetPage.totalElements.toString())
            headers.add("X-PAGE-Count", assetPage.totalPages.toString())
            ResponseEntity(assetPage.content.map { it.toAssetDto() }.toMutableList(), headers, HttpStatus.OK)
        } catch (e: Exception) {
            ResponseEntity(
                ErrorResponse(
                    ErrorCodes.UNEXPECTED_SERVER_ERROR, e.message,
                    (" Cause: " + e.cause + " "+e.cause?.cause) ?: e.message
                ), HttpStatus.INTERNAL_SERVER_ERROR
            )
        }
    }*/

    @GetMapping("/{assetId}/services")
    //@PreAuthorize("hasAnyAuthority('ncr-client', 'ncr-admin')")
    fun listActiveAssetService(@PathVariable assetId: String): ResponseEntity<Any?> {
        logger.info("getting active asset service list")
        return try {
            val serviceList = serviceService.findServiceByAsset(assetId)
            ResponseEntity(serviceList.map { it.toServiceDto() }.toMutableList(), HttpStatus.OK)
        } catch (e: Exception) {
            ResponseEntity(
                ErrorResponse(
                    ErrorCodes.INVALID_REQUEST_ERROR, e.message,
                    (" Cause: " + e.cause + " "+e.cause?.cause) ?: e.message
                ), HttpStatus.BAD_REQUEST
            )
        }
    }

    @PatchMapping("/{assetId}/accept")
    //@PreAuthorize("hasAnyAuthority('ncr-client', 'ncr-admin')")
    fun accept(@PathVariable assetId: String): ResponseEntity<Any?> {
        logger.info("Accept asset by id $assetId")
        return try {
            //TODO:: Impl Accept Asset Functionality



            ResponseEntity(null, HttpStatus.OK)
        } catch (e: Exception) {
            ResponseEntity(
                ErrorResponse(
                    ErrorCodes.RECORD_NOT_FOUND_ERROR, e.message,
                    (" Cause: " + e.cause + " "+e.cause?.cause) ?: e.message
                ), HttpStatus.NOT_FOUND
            )
        }
    }

    @PatchMapping("/{assetId}/reject")
    //@PreAuthorize("hasAnyAuthority('ncr-client', 'ncr-admin')")
    fun reject(@PathVariable assetId: String): ResponseEntity<Any?> {
        logger.info("Reject asset by id $assetId")
        return try {
            //TODO:: Impl reject Asset Functionality



            ResponseEntity(null, HttpStatus.OK)
        } catch (e: Exception) {
            ResponseEntity(
                ErrorResponse(
                    ErrorCodes.RECORD_NOT_FOUND_ERROR, e.message,
                    (" Cause: " + e.cause) ?: e.message
                ), HttpStatus.NOT_FOUND
            )
        }
    }

    @PutMapping("/{assetId}")
    //@PreAuthorize("hasAnyAuthority('ncr-client', 'ncr-admin')")
    fun updateAsset(
        principal: Principal?,
        @PathVariable assetId: String,
        @RequestBody assetDto: AssetDto
    ): ResponseEntity<Any?> {
        logger.info("Updating asset by id $assetId")
        return try {
            val proposalId = assetService.proposeUpdate(assetId, assetDto, principal.getName())

            assetDto.services?.forEach {
                serviceService.createService(it.toModelAssetService(principal.getName(), assetId))
            }

            ResponseEntity(proposalId, HttpStatus.OK)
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

    @DeleteMapping("/{assetId}")
    //@PreAuthorize("hasAnyAuthority('ncr-client', 'ncr-admin')")
    fun deleteAssetById(principal: Principal?, @PathVariable assetId: String): ResponseEntity<Any> {
        logger.info("Deleting asset id: $assetId By $principal")
        return try {
            assetService.deleteAsset(assetId)
            ResponseEntity("Asset deleted by id $assetId", HttpStatus.OK)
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
