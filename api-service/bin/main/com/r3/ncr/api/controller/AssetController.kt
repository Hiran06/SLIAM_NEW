package com.r3.ncr.api.controller

import com.r3.ncr.api.dto.*
import com.r3.ncr.api.dto.filter.AssetRequestFilter
import com.r3.ncr.api.exception.SiteNotExistException
import com.r3.ncr.api.extensions.getName
import com.r3.ncr.api.model.enum.AssetStatus
import com.r3.ncr.api.service.AssetService
import com.r3.ncr.api.service.ServiceService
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
    //@PreAuthorize("hasAuthority('ncr_admin')")
    fun createAsset(principal: Principal?, @RequestBody assetDto: AssetDto): ResponseEntity<Any?> {
        return try {
            //TODO:: If User is Customer then mark the Asset status as Pending for Approval
            var siteId: String? = null
            if(assetDto.site != null && assetDto.customer != null){
                if(assetDto.site.id.isNullOrEmpty()){
                    siteId = siteService.createSite(assetDto.site.toModel(principal.getName()))
                }else if(!siteService.isValidCustomerSite(assetDto.site.id!!, assetDto.customer.id!!)){
                    throw SiteNotExistException("Not a valid customer site: "+assetDto.site.id)
                }
            }

            val assetId = assetService.createAsset(assetDto.toModel(principal.getName(), siteId, null))
            if(assetDto.services?.isNotEmpty()!!){
                val serviceList = assetDto.services.map{ it.copy(assetId = assetId) }
                serviceList.forEach {
                    serviceService.createService(it.toModel(principal.getName()))
                }
            }

            ResponseEntity(assetService.getAssetById(assetId).toAssetDto(serviceService.findServiceByAsset(assetId)), HttpStatus.OK)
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
    //@PreAuthorize("hasAuthority('ncr_admin')")
    fun getAllActiveAsset(
        @RequestParam status: String?,
        @RequestParam contractId: String?,
        @RequestParam(defaultValue = "0") page: Int,
        @RequestParam(defaultValue = "50") size: Int
    ): ResponseEntity<Any?> {
        logger.info("getting active asset list")
        return try {
            val pageable: Pageable = PageRequest.of(page, size)
            val assetPage = assetService.listActiveAsset(AssetRequestFilter(status?.let { AssetStatus.valueOf(it) }, contractId), pageable)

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
    //@PreAuthorize("hasAuthority('ncr-customer') or hasAuthority('ncr-admin')")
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
    @GetMapping("/findByContract")
    //@PreAuthorize("hasAuthority('ncr_admin')")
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
    }
    @GetMapping("/{assetId}")
    //@PreAuthorize("hasAuthority('ncr')")
    fun getAssetById(@PathVariable assetId: String): ResponseEntity<Any?> {
        logger.info("getting asset by id $assetId")
        return try {
            val asset = assetService.getAssetById(assetId)
            ResponseEntity(asset.toAssetDto(serviceService.findServiceByAsset(assetId)), HttpStatus.OK)
        } catch (e: Exception) {
            ResponseEntity(
                ErrorResponse(
                    ErrorCodes.RECORD_NOT_FOUND_ERROR, e.message,
                    (" Cause: " + e.cause + " "+e.cause?.cause) ?: e.message
                ), HttpStatus.NOT_FOUND
            )
        }
    }

    @GetMapping("/findByStatus")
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
    }

    @GetMapping("/{assetId}/services")
    //@PreAuthorize("hasAuthority('ncr_admin')")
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
    //@PreAuthorize("hasAuthority('ncr_admin')")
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
    //@PreAuthorize("hasAuthority('ncr_admin')")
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
    //@PreAuthorize("hasAuthority('ncr_admin')")
    fun updateAsset(
        principal: Principal?,
        @PathVariable assetId: String,
        @RequestBody assetDto: AssetDto
    ): ResponseEntity<Any?> {
        logger.info("Updating asset by id $assetId")
        return try {
            val asset = assetService.updateAsset(assetId, assetDto.toModel(principal.getName()))
            ResponseEntity(asset.toAssetDto(), HttpStatus.OK)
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
    //@PreAuthorize("hasAuthority('ncr_admin')")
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
