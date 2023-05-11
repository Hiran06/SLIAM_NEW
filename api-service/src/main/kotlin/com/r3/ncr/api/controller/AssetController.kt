package com.r3.ncr.api.controller

import com.r3.ncr.api.dto.*
import com.r3.ncr.api.exception.SiteNotExistException
import com.r3.ncr.api.extensions.getName
import com.r3.ncr.api.extensions.isCustomerUser
import com.r3.ncr.api.service.AssetAuditService
import com.r3.ncr.api.service.AssetService
import com.r3.ncr.api.service.KeycloakManagementService
import com.r3.ncr.api.service.SiteService
import com.r3.ncr.cordapp.states.asset.AssetIdentifier
import com.r3.ncr.cordapp.states.asset.AssetProposalAction
import com.r3.ncr.cordapp.states.asset.AssetProposalStatus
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
    private val assetAuditService: AssetAuditService,
    private var userService: KeycloakManagementService
) {

    private val logger: Logger = LoggerFactory.getLogger(AssetController::class.java)

    @PostMapping
    public fun proposeCreateAsset(principal: Principal?, @RequestBody assetDto: AssetDto): ResponseEntity<Any?> {
        return try {
            if(assetDto.site != null && assetDto.customer != null && assetDto.site.id != null
                && !siteService.isValidCustomerSite(assetDto.site.id, assetDto.customer.id!!)){
                    throw SiteNotExistException("Not a valid customer site: "+assetDto.site.id)
            }

            val assetResult: AssetIdentifier? = assetService.proposeAssetIssuance(assetDto, principal.getName(), isCustomerUser())
            ResponseEntity(assetService.getAssetById(assetResult?.assetId.toString()).toAssetDto()
                .copy(proposalId = assetResult?.proposalId.toString()), HttpStatus.OK)
        } catch (e: DataIntegrityViolationException) {
            val stackTrace = e.stackTrace[0]
            ResponseEntity(
                ErrorResponse(
                    ErrorCodes.DUPLICATE_RECORD_ERROR, e.message,
                    (" Cause: $e " + e.cause + " "+e.cause?.cause)
                            + " Trace: ${stackTrace.fileName}${stackTrace.methodName}${stackTrace.lineNumber}"
                ), HttpStatus.INTERNAL_SERVER_ERROR
            )
        } catch (e: Exception) {
            val stackTrace = e.stackTrace[0]
            ResponseEntity(
                ErrorResponse(
                    ErrorCodes.INVALID_REQUEST_ERROR, e.message,
                    (" Cause: $e " + e.cause + " "+e.cause?.cause)
                            +" Trace: ${stackTrace.fileName}${stackTrace.methodName}${stackTrace.lineNumber}"
                ), HttpStatus.BAD_REQUEST
            )
        }
    }

    @GetMapping
    fun getAllActiveAsset(
        @RequestParam paramMap: MutableMap<String, String>,
        @RequestParam(defaultValue = "0") page: Int,
        @RequestParam(defaultValue = "50") size: Int
    ): ResponseEntity<Any?> {
        logger.info("getting active asset list")
        return try {
            val pageable: Pageable = PageRequest.of(page, size)

            if(isCustomerUser()){
                paramMap["customerId"] = userService.getAuthenticCustomerId()!!
            }
            val assetPage = assetService.listActiveAsset(paramMap , pageable)

            val headers = HttpHeaders()
            headers.add("X-Total-Count", assetPage.totalElements.toString())
            headers.add("X-PAGE-Count", assetPage.totalPages.toString())
            ResponseEntity(assetPage.content.map { it.toAssetDto() }.toMutableList(), headers, HttpStatus.OK)
        } catch (e: Exception) {
            val stackTrace = e.stackTrace[0]
            ResponseEntity(
                ErrorResponse(
                    ErrorCodes.UNEXPECTED_SERVER_ERROR, e.message,
                    (" Cause: $e " + e.cause + " "+e.cause?.cause)
                            +" Trace: ${stackTrace.fileName}${stackTrace.methodName}${stackTrace.lineNumber}"
                ), HttpStatus.INTERNAL_SERVER_ERROR
            )
        }
    }

    @GetMapping("/{assetId}")
    fun getAssetById(@PathVariable assetId: String): ResponseEntity<Any?> {
        logger.info("getting asset by id $assetId")
        return try {
            val asset = assetService.getAssetById(assetId)
            ResponseEntity(asset.toAssetDto(), HttpStatus.OK)
        } catch (e: Exception) {
            val stackTrace = e.stackTrace[0]
            ResponseEntity(
                ErrorResponse(
                    ErrorCodes.RECORD_NOT_FOUND_ERROR, e.message,
                    (" Cause: $e " + e.cause + " "+e.cause?.cause)
                            +" Trace: ${stackTrace.fileName}${stackTrace.methodName}${stackTrace.lineNumber}"
                ), HttpStatus.NOT_FOUND
            )
        }
    }

    @GetMapping("/{assetId}/history")
    fun listAssetActivityHistory(@PathVariable assetId: String,
                                 @RequestParam filterMap: Map<String, String>,
                                 @RequestParam(defaultValue = "0") page: Int,
                                 @RequestParam(defaultValue = "100") size: Int): ResponseEntity<Any?> {
        logger.info("getting asset history list")
        return try {
            val assetHistoryList = assetService.listActivityHistoryByAsset(assetId, filterMap)
            ResponseEntity(assetHistoryList, HttpStatus.OK)
        } catch (e: Exception) {
            val stackTrace = e.stackTrace[0]
            ResponseEntity(
                ErrorResponse(
                    ErrorCodes.INVALID_REQUEST_ERROR, e.message,
                    (" Cause: $e " + e.cause + " "+e.cause?.cause)
                            +" Trace: ${stackTrace.fileName}${stackTrace.methodName}${stackTrace.lineNumber}"
                ), HttpStatus.BAD_REQUEST
            )
        }
    }

    @PatchMapping("/{assetId}/proposal/{proposalId}")
    fun getProposalDetail(principal: Principal?,
               @PathVariable assetId: String,
               @PathVariable proposalId: String): ResponseEntity<Any?> {
        logger.info("Get asset proposal by id $proposalId")
        return try {
            val proposalDto = assetService.getAssetProposalByProposalId(assetId, proposalId, isCustomerUser())
            ResponseEntity(proposalDto, HttpStatus.OK)
        } catch (e: Exception) {
            val stackTrace = e.stackTrace[0]
            ResponseEntity(
                ErrorResponse(
                    ErrorCodes.RECORD_NOT_FOUND_ERROR, e.message,
                    (" Cause: $e " + e.cause)
                            + " Trace: ${stackTrace.fileName}${stackTrace.methodName}${stackTrace.lineNumber}"
                ), HttpStatus.NOT_FOUND
            )
        }
    }

    @GetMapping("/{assetId}/pending-action")
    fun listPendingActionItems(principal: Principal?,
                                @PathVariable assetId: String,
                               @RequestParam paramCustomerId: String?,
                               @RequestParam action: AssetProposalAction?,
                               @RequestParam(defaultValue = "0") page: Int,
                               @RequestParam(defaultValue = "100") size: Int): ResponseEntity<Any?> {
        logger.info("getting asset pending action Items")
        return try {
            val filterCustomerId: String? = if(isCustomerUser()){
                userService.getAuthenticCustomerId()
            }else{
                paramCustomerId
            }

            val assetPendingActionItems = assetService.listProposal(assetId, filterCustomerId, AssetProposalStatus.Proposed, action, isCustomerUser())
            ResponseEntity(assetPendingActionItems, HttpStatus.OK)
        } catch (e: Exception) {
            val stackTrace = e.stackTrace[0]
            ResponseEntity(
                ErrorResponse(
                    ErrorCodes.INVALID_REQUEST_ERROR, e.message,
                    (" Cause: $e " + e.cause + " "+e.cause?.cause)
                            + " Trace: ${stackTrace.fileName}${stackTrace.methodName}${stackTrace.lineNumber}"
                ), HttpStatus.BAD_REQUEST
            )
        }
    }

    @PatchMapping("/{assetId}/proposal/{proposalId}/accept")
    fun approveProposal(principal: Principal?,
                @PathVariable assetId: String,
               @PathVariable proposalId: String
    ): ResponseEntity<Any?> {
        logger.info("Accept asset proposal by id $proposalId")
        return try {
            assetService.acceptAssetProposal(assetId, proposalId, principal.getName(), isCustomerUser())
            ResponseEntity(proposalId, HttpStatus.OK)
        } catch (e: Exception) {
            val stackTrace = e.stackTrace[0]
            ResponseEntity(
                ErrorResponse(
                    ErrorCodes.RECORD_NOT_FOUND_ERROR, e.message,
                    (" Cause: $e " + e.cause + " "+e.cause?.cause)
                            + " Trace: ${stackTrace.fileName}${stackTrace.methodName}${stackTrace.lineNumber}"
                ), HttpStatus.NOT_FOUND
            )
        }
    }

    @PatchMapping("/{assetId}/proposal/{proposalId}/reject")
    fun rejectProposal(principal: Principal?,
               @PathVariable assetId: String,
               @PathVariable proposalId: String,
               @RequestParam rejectionReason: String?
    ): ResponseEntity<Any?> {
        logger.info("Reject asset proposal by id $proposalId")
        return try {
            assetService.rejectAssetProposal(assetId, proposalId, principal.getName(), rejectionReason, isCustomerUser())
            ResponseEntity(proposalId, HttpStatus.OK)
        } catch (e: Exception) {
            val stackTrace = e.stackTrace[0]
            ResponseEntity(
                ErrorResponse(
                    ErrorCodes.RECORD_NOT_FOUND_ERROR, e.message,
                    (" Cause: $e " + e.cause)
                            + " Trace: ${stackTrace.fileName}${stackTrace.methodName}${stackTrace.lineNumber}"
                ), HttpStatus.NOT_FOUND
            )
        }
    }

    @PatchMapping("/{assetId}/retire")
    fun retireAssetProposal(principal: Principal?,
               @PathVariable assetId: String): ResponseEntity<Any?> {
        logger.info("Retire asset by id $assetId")
        return try {
            val proposalId = assetService.proposeAssetRetirement(assetId, principal.getName(), isCustomerUser())
            ResponseEntity(proposalId, HttpStatus.OK)
        } catch (e: Exception) {
            ResponseEntity(
                ErrorResponse(
                    ErrorCodes.RECORD_NOT_FOUND_ERROR, e.message,
                    (" Cause: $e " +e.cause) ?: e.message
                ), HttpStatus.NOT_FOUND
            )
        }
    }

    @PutMapping("/{assetId}")
    fun proposeAssetUpdate (
        principal: Principal?,
        @PathVariable assetId: String,
        @RequestBody assetDto: AssetDto
    ): ResponseEntity<Any?> {
        logger.info("Updating asset by id $assetId")
        return try {
            val proposalId = assetService.proposeAssetUpdate(assetId, assetDto, principal.getName(), isCustomerUser())
            ResponseEntity(proposalId, HttpStatus.OK)
        } catch (ex: Exception) {
            val stackTrace = ex.stackTrace[0]

            when (ex) {
                is IllegalAccessException, is IllegalStateException, is JpaObjectRetrievalFailureException -> {
                    ResponseEntity(
                        ErrorResponse(ErrorCodes.RECORD_NOT_FOUND_ERROR, ex.message, " Cause: " + ex+" "+ ex.cause + " "+ex.cause?.cause
                                +" Trace: ${stackTrace.fileName}${stackTrace.methodName}${stackTrace.lineNumber}"
                        ),
                        HttpStatus.NOT_FOUND
                    )
                }

                else -> ResponseEntity(
                    ErrorResponse(
                        ErrorCodes.INVALID_REQUEST_ERROR,
                        ex.message,
                        " Cause: $ex" + ex.cause + " "+ex.cause?.cause
                        + " Trace: ${stackTrace.fileName}${stackTrace.methodName}${stackTrace.lineNumber}"
                    ), HttpStatus.BAD_REQUEST
                )
            }
        }
    }

    @PatchMapping("/perform-audit/{assetId}")
    fun performAudit(principal: Principal?,
                     @PathVariable assetId: String?): ResponseEntity<Any?> {
        logger.info("perform Audit of all the Asset")
        return try {
            if(!assetId.isNullOrBlank()){
                ResponseEntity(assetAuditService.auditSingleAsset(assetId!!), HttpStatus.OK)
            }else{
                ResponseEntity(assetAuditService.auditAllAsset(), HttpStatus.OK)
            }
        } catch (e: Exception) {
            ResponseEntity(
                ErrorResponse(
                    ErrorCodes.UNEXPECTED_SERVER_ERROR, e.message,
                    (" Cause: $e " + e.cause) ?: e.message
                ), HttpStatus.NOT_FOUND
            )
        }
    }

}
