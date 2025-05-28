package com.r3.ncr.api.controller

import com.r3.ncr.api.dto.ContractDto
import com.r3.ncr.api.dto.ErrorCodes
import com.r3.ncr.api.dto.ErrorResponse
import com.r3.ncr.api.dto.toAssetDto
import com.r3.ncr.api.exception.ExceptionMessages.Companion.ASSET_FETCH_FAILED
import com.r3.ncr.api.exception.ExceptionMessages.Companion.ASSET_HISTORY_FETCH_FAILED
import com.r3.ncr.api.exception.ExceptionMessages.Companion.AUTOMATION_RULE_FAILED
import com.r3.ncr.api.exception.ExceptionMessages.Companion.CUSTOMER_MAP_FETCH_FAILED
import com.r3.ncr.api.exception.ExceptionMessages.Companion.INTERNAL_ERROR
import com.r3.ncr.api.exception.ExceptionMessages.Companion.TRY_AGAIN
import com.r3.ncr.api.extensions.HEADER_PAGINATION_PAGE_COUNT
import com.r3.ncr.api.extensions.HEADER_PAGINATION_TOTAL_COUNT
import com.r3.ncr.api.extensions.isCustomerUser
import com.r3.ncr.api.service.AssetAuditService
import com.r3.ncr.api.service.AssetService
import com.r3.ncr.api.service.ContractService
import com.r3.ncr.api.service.KeycloakManagementService
import org.slf4j.Logger
import org.slf4j.LoggerFactory
import org.springframework.data.domain.PageRequest
import org.springframework.data.domain.Pageable
import org.springframework.http.HttpHeaders
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.*

@RestController
@RequestMapping("/assets")
class AssetController(
    private val assetService: AssetService,
    private val contractService: ContractService,
    private val assetAuditService: AssetAuditService,
    private var userService: KeycloakManagementService
) {

    private val logger: Logger = LoggerFactory.getLogger(AssetController::class.java)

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
            logger.error("$ASSET_FETCH_FAILED ${e.message}")
            ResponseEntity(
                ErrorResponse(ErrorCodes.UNEXPECTED_SERVER_ERROR, "$ASSET_FETCH_FAILED $TRY_AGAIN"),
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
            logger.error("$ASSET_FETCH_FAILED ${e.message}}")
            ResponseEntity(
                ErrorResponse(ErrorCodes.RECORD_NOT_FOUND_ERROR, "$ASSET_FETCH_FAILED $TRY_AGAIN"),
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
            logger.error("$ASSET_HISTORY_FETCH_FAILED ${e.message}")
            ResponseEntity(
                ErrorResponse(ErrorCodes.INVALID_REQUEST_ERROR, "$ASSET_HISTORY_FETCH_FAILED $TRY_AGAIN"),
                HttpStatus.BAD_REQUEST
            )
        }
    }

    @GetMapping("/perform-audit")
    fun performAudit(): ResponseEntity<Any?> {
        logger.info("perform Audit of all the Asset")
        return try {
            ResponseEntity(assetAuditService.auditAssets(), HttpStatus.OK)
        } catch (e: Exception) {
            logger.error("$AUTOMATION_RULE_FAILED ${e.message}");
            ResponseEntity(
                ErrorResponse(ErrorCodes.UNEXPECTED_SERVER_ERROR, "$AUTOMATION_RULE_FAILED $TRY_AGAIN"),
                HttpStatus.INTERNAL_SERVER_ERROR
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
                ResponseEntity(
                    ErrorResponse(ErrorCodes.UNEXPECTED_SERVER_ERROR, "Either AssetId or Frozen Status not provided"), HttpStatus.NOT_FOUND
                )
            }
        } catch (e: Exception) {
            logger.error("Manage Freeze Asset Failed. ${e.message}");
            ResponseEntity(
                ErrorResponse(ErrorCodes.UNEXPECTED_SERVER_ERROR, INTERNAL_ERROR), HttpStatus.NOT_FOUND
            )
        }
    }

    @GetMapping("/asset-class-services-map")
    fun getAssetClassServices(
        @RequestParam paramMap: MutableMap<String, String>,
        @RequestParam(defaultValue = "0") page: Int,
        @RequestParam(defaultValue = "100") size: Int
    ): ResponseEntity<Any?> {
        logger.info("getting active customer map for asset")
        return try {
            val pageable: Pageable = PageRequest.of(page, size)

            if (isCustomerUser()) {
                paramMap["customerNbr"] = userService.getAuthenticCustomerNbr()!!
            }
            paramMap["isdeleted"] = "false"
            val assetClassServices = assetService.listAssetClassServices(paramMap, pageable)

            ResponseEntity(assetClassServices, HttpStatus.OK)
        } catch (e: Exception) {
            logger.error("$CUSTOMER_MAP_FETCH_FAILED ${e.message}")
            ResponseEntity(
                ErrorResponse(ErrorCodes.UNEXPECTED_SERVER_ERROR, "$CUSTOMER_MAP_FETCH_FAILED $TRY_AGAIN"),
                HttpStatus.INTERNAL_SERVER_ERROR
            )
        }
    }

}
