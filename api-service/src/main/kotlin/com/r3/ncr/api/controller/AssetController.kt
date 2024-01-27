package com.r3.ncr.api.controller

import com.r3.ncr.api.dto.*
import com.r3.ncr.api.exception.SiteNotExistException
import com.r3.ncr.api.extensions.*
import com.r3.ncr.api.service.*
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
    private val contractService: ContractService,
    private val assetAuditService: AssetAuditService,
    private var userService: KeycloakManagementService
) {

    private val logger: Logger = LoggerFactory.getLogger(AssetController::class.java)

    @PostMapping
    public fun proposeCreateAsset(principal: Principal, @RequestBody assetDto: AssetDto): ResponseEntity<Any?> {
        return try {
            if (assetDto.site != null && assetDto.customer != null && assetDto.site.id != null
                && !siteService.isValidCustomerSite(assetDto.site.id, assetDto.customer.id!!)
            ) {
                throw SiteNotExistException("Not a valid customer site: " + assetDto.site.id)
            }

            val assetResult: AssetIdentifier? =
                assetService.proposeAssetIssuance(assetDto, principal.loginId(), isCustomerUser())
            ResponseEntity(
                assetService.getAssetById(assetResult?.assetId.toString())
                    .copy(proposalId = assetResult?.proposalId.toString()), HttpStatus.OK
            )
        } catch (e: DataIntegrityViolationException) {
            ResponseEntity(
                ErrorResponse(ErrorCodes.DUPLICATE_RECORD_ERROR, e.message, e.formatMessage()),
                HttpStatus.INTERNAL_SERVER_ERROR
            )
        } catch (e: Exception) {
            ResponseEntity(
                ErrorResponse(ErrorCodes.INVALID_REQUEST_ERROR, e.message, e.formatMessage()),
                HttpStatus.BAD_REQUEST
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

            if (isCustomerUser()) {
                paramMap["customerNbr"] = userService.getAuthenticCustomerNbr()!!
            }
            val assetPage = assetService.listAsset(paramMap, pageable)

            val headers = HttpHeaders()
            headers.add(HEADER_PAGINATION_TOTAL_COUNT, assetPage.totalElements.toString())
            headers.add(HEADER_PAGINATION_PAGE_COUNT, assetPage.totalPages.toString())
            ResponseEntity(assetPage.content.map {
                val contractDtos = it.contractAssets.map { ca ->
                    val contract = contractService.getContractFromOffLedgerById(ca.contractId!!)
                    ContractDto(
                        id = contract!!.id,
                        contractNbr = contract.contractNbr,
                        contractModifier = contract.contractModifier,
                        category = contract.category,
                        status = contract.status
                    )
                }
                it.toAssetDto().copy(contracts = contractDtos)
            }, headers, HttpStatus.OK)
        } catch (e: Exception) {
            ResponseEntity(
                ErrorResponse(ErrorCodes.UNEXPECTED_SERVER_ERROR, e.message, e.formatMessage()),
                HttpStatus.INTERNAL_SERVER_ERROR
            )
        }
    }

    @GetMapping("/{assetId}")
    fun getAssetById(@PathVariable assetId: String): ResponseEntity<Any?> {
        logger.info("getting asset by id $assetId")
        return try {
            val asset = assetService.getAssetById(assetId)
            ResponseEntity(asset, HttpStatus.OK)
        } catch (e: Exception) {
            ResponseEntity(
                ErrorResponse(ErrorCodes.RECORD_NOT_FOUND_ERROR, e.message, e.formatMessage()),
                HttpStatus.NOT_FOUND
            )
        }
    }

    @GetMapping("/{assetId}/history")
    fun listAssetActivityHistory(
        @PathVariable assetId: String,
        @RequestParam filterMap: MutableMap<String, String>,
        @RequestParam(defaultValue = "0") page: Int,
        @RequestParam(defaultValue = "10") size: Int
    ): ResponseEntity<Any?> {
        logger.info("getting asset history list")
        return try {
            val pageable: Pageable = PageRequest.of(page, size)
            val assetHistoryPage = assetService.listHistoryByAssetIdAndFilter(assetId, filterMap, pageable)

            val headers = HttpHeaders()
            headers.add(HEADER_PAGINATION_TOTAL_COUNT, assetHistoryPage.totalElements.toString())
            headers.add(HEADER_PAGINATION_PAGE_COUNT, assetHistoryPage.totalPages.toString())
            ResponseEntity(assetHistoryPage.content, headers, HttpStatus.OK)
        } catch (e: Exception) {
            ResponseEntity(
                ErrorResponse(ErrorCodes.INVALID_REQUEST_ERROR, e.message, e.formatMessage()),
                HttpStatus.BAD_REQUEST
            )
        }
    }

    @PatchMapping("/{assetId}/proposal/{proposalId}")
    fun getProposalDetail(
        principal: Principal,
        @PathVariable assetId: String,
        @PathVariable proposalId: String
    ): ResponseEntity<Any?> {
        logger.info("Get asset proposal by id $proposalId")
        return try {
            val proposalDto = assetService.getAssetProposalByProposalId(assetId, proposalId, isCustomerUser())
            ResponseEntity(proposalDto, HttpStatus.OK)
        } catch (e: Exception) {
            ResponseEntity(
                ErrorResponse(ErrorCodes.RECORD_NOT_FOUND_ERROR, e.message, e.formatMessage()),
                HttpStatus.NOT_FOUND
            )
        }
    }

    @GetMapping("/{assetId}/pending-action")
    fun listPendingActionItems(
        principal: Principal,
        @PathVariable assetId: String,
        @RequestParam paramCustomerId: String?,
        @RequestParam action: AssetProposalAction?,
        @RequestParam(defaultValue = "0") page: Int,
        @RequestParam(defaultValue = "100") size: Int
    ): ResponseEntity<Any?> {
        logger.info("getting asset pending action Items")
        return try {
            val filterCustomerNbr: String? = if (isCustomerUser()) {
                userService.getAuthenticCustomerNbr()
            } else {
                paramCustomerId
            }

            val assetPendingActionItems = assetService.listProposal(
                assetId,
                filterCustomerNbr,
                AssetProposalStatus.Proposed,
                action,
                isCustomerUser()
            )
            ResponseEntity(assetPendingActionItems, HttpStatus.OK)
        } catch (e: Exception) {
            ResponseEntity(
                ErrorResponse(ErrorCodes.INVALID_REQUEST_ERROR, e.message, e.formatMessage()),
                HttpStatus.BAD_REQUEST
            )
        }
    }

    @PatchMapping("/{assetId}/proposal/{proposalId}/accept")
    fun approveProposal(
        principal: Principal,
        @PathVariable assetId: String,
        @PathVariable proposalId: String
    ): ResponseEntity<Any?> {
        logger.info("Accept asset proposal by id $proposalId")
        return try {
            assetService.acceptAssetProposal(assetId, proposalId, principal.loginId(), isCustomerUser())
            ResponseEntity(proposalId, HttpStatus.OK)
        } catch (e: Exception) {
            ResponseEntity(
                ErrorResponse(ErrorCodes.RECORD_NOT_FOUND_ERROR, e.message, e.formatMessage()),
                HttpStatus.NOT_FOUND
            )
        }
    }

    @PatchMapping("/{assetId}/proposal/{proposalId}/reject")
    fun rejectProposal(
        principal: Principal,
        @PathVariable assetId: String,
        @PathVariable proposalId: String,
        @RequestParam rejectionReason: String?
    ): ResponseEntity<Any?> {
        logger.info("Reject asset proposal by id $proposalId")
        return try {
            assetService.rejectAssetProposal(
                assetId,
                proposalId,
                principal.loginId(),
                rejectionReason,
                isCustomerUser()
            )
            ResponseEntity(proposalId, HttpStatus.OK)
        } catch (e: Exception) {
            ResponseEntity(
                ErrorResponse(ErrorCodes.RECORD_NOT_FOUND_ERROR, e.message, e.formatMessage()), HttpStatus.NOT_FOUND
            )
        }
    }

    @PatchMapping("/{assetId}/retire")
    fun retireAssetProposal(
        principal: Principal,
        @PathVariable assetId: String
    ): ResponseEntity<Any?> {
        logger.info("Retire asset by id $assetId")
        return try {
            val proposalId = assetService.proposeAssetRetirement(assetId, principal.loginId(), isCustomerUser())
            ResponseEntity(proposalId, HttpStatus.OK)
        } catch (e: Exception) {
            ResponseEntity(
                ErrorResponse(
                    ErrorCodes.RECORD_NOT_FOUND_ERROR, e.message, e.formatMessage()
                ), HttpStatus.NOT_FOUND
            )
        }
    }

    @PutMapping("/{assetId}")
    fun proposeAssetUpdate(
        principal: Principal,
        @PathVariable assetId: String,
        @RequestBody assetDto: AssetDto
    ): ResponseEntity<Any?> {
        logger.info("Updating asset by id $assetId")
        return try {
            val proposalId = assetService.proposeAssetUpdate(assetId, assetDto, principal.loginId(), isCustomerUser())
            ResponseEntity(proposalId, HttpStatus.OK)
        } catch (ex: Exception) {
            val stackTrace = ex.stackTrace[0]

            when (ex) {
                is IllegalAccessException, is IllegalStateException, is JpaObjectRetrievalFailureException -> {
                    ResponseEntity(
                        ErrorResponse(ErrorCodes.RECORD_NOT_FOUND_ERROR, ex.message, ex.formatMessage()),
                        HttpStatus.NOT_FOUND
                    )
                }

                else -> ResponseEntity(
                    ErrorResponse(
                        ErrorCodes.INVALID_REQUEST_ERROR, ex.message, ex.formatMessage()
                    ), HttpStatus.BAD_REQUEST
                )
            }
        }
    }

    @GetMapping("/perform-audit")
    fun performAudit(): ResponseEntity<Any?> {
        logger.info("perform Audit of all the Asset")
        return try {
            ResponseEntity(assetAuditService.auditAssets(), HttpStatus.OK)
        } catch (e: Exception) {
            ResponseEntity(
                ErrorResponse(ErrorCodes.UNEXPECTED_SERVER_ERROR, e.message, e.formatMessage()), HttpStatus.NOT_FOUND
            )
        }
    }

    @PatchMapping("/{assetId}/manage-update-frozen/{frozenStatus}")
    fun manageUpdateFrozenFlag(
        @PathVariable assetId: String?,
        @PathVariable frozenStatus: Boolean?
    ): ResponseEntity<Any?> {
        logger.info("manageUpdateFrozenFlag: AssetId- $assetId frozenStatus- $frozenStatus")
        return try {
            if (!assetId.isNullOrBlank() || frozenStatus == null) {
                ResponseEntity(assetService.manageUpdateFrozenFlag(assetId!!, frozenStatus!!), HttpStatus.OK)
            }else{
                throw DataIntegrityViolationException("either AssetId or Frozen Status not provided")
            }
        } catch (e: Exception) {
            ResponseEntity(
                ErrorResponse(ErrorCodes.UNEXPECTED_SERVER_ERROR, e.message, e.formatMessage()), HttpStatus.NOT_FOUND
            )
        }
    }

    @GetMapping("/asset-class-services-map")
    fun getAssetClassServices(
        @RequestParam paramMap: MutableMap<String, String>,
        @RequestParam(defaultValue = "0") page: Int,
        @RequestParam(defaultValue = "100") size: Int
    ): ResponseEntity<Any?> {
        logger.info("getting active asset list")
        return try {
            val pageable: Pageable = PageRequest.of(page, size)

            if (isCustomerUser()) {
                paramMap["customerNbr"] = userService.getAuthenticCustomerNbr()!!
            }
            val assetClassServicePage = assetService.listAssetClassServices(paramMap, pageable)

            val headers = HttpHeaders()
            headers.add(HEADER_PAGINATION_TOTAL_COUNT, assetClassServicePage.totalElements.toString())
            headers.add(HEADER_PAGINATION_PAGE_COUNT, assetClassServicePage.totalPages.toString())
            ResponseEntity(assetClassServicePage.content, headers, HttpStatus.OK)
        } catch (e: Exception) {
            ResponseEntity(
                ErrorResponse(ErrorCodes.UNEXPECTED_SERVER_ERROR, e.message, e.formatMessage()),
                HttpStatus.INTERNAL_SERVER_ERROR
            )
        }
    }

}
