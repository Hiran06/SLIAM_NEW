package com.r3.ncr.api.controller

import com.r3.ncr.api.dto.ErrorCodes
import com.r3.ncr.api.dto.ErrorResponse
import com.r3.ncr.api.exception.ExceptionMessages.Companion.ASSET_FETCH_FAILED
import com.r3.ncr.api.exception.ExceptionMessages.Companion.INTERNAL_ERROR
import com.r3.ncr.api.exception.ExceptionMessages.Companion.TRY_AGAIN
import com.r3.ncr.api.extensions.HEADER_PAGINATION_PAGE_COUNT
import com.r3.ncr.api.extensions.HEADER_PAGINATION_TOTAL_COUNT
import com.r3.ncr.api.extensions.formatMessage
import com.r3.ncr.api.service.ContractService
import org.slf4j.Logger
import org.slf4j.LoggerFactory
import org.springframework.data.domain.PageRequest
import org.springframework.data.domain.Pageable
import org.springframework.data.domain.Sort
import org.springframework.http.HttpHeaders
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.*


@RestController
@RequestMapping("/contracts")
class ContractController(
    private val contractService: ContractService
) {

    private val logger: Logger = LoggerFactory.getLogger(ContractController::class.java)

    @GetMapping
    fun listActiveContract(
        @RequestParam paramMap: Map<String, String>,
        @RequestParam(defaultValue = "0") page: Int,
        @RequestParam(defaultValue = "50") size: Int,
        @RequestParam(required = false) sortBy: String?,
        @RequestParam(required = false) sortOrder: String?
    ): ResponseEntity<Any?> {
        logger.info("getting active contract list")
        return try {
            val allowedSortFields = setOf("contractNbr", "contractModifier", "status", "updatedAt")
            val sort = if (!sortBy.isNullOrBlank() && allowedSortFields.contains(sortBy)) {
                val direction = if (sortOrder?.uppercase() == "DESC") Sort.Direction.DESC else Sort.Direction.ASC
                Sort.by(direction, sortBy)
            } else Sort.unsorted()
            val pageable: Pageable = PageRequest.of(page, size, sort)
            val contractPage = contractService.listContract(paramMap, pageable)

            val headers = HttpHeaders()
            headers.add(HEADER_PAGINATION_TOTAL_COUNT, contractPage.totalElements.toString())
            headers.add(HEADER_PAGINATION_PAGE_COUNT, contractPage.totalPages.toString())
            ResponseEntity(contractPage.content, headers, HttpStatus.OK)
        } catch (e: Exception) {
            logger.error(e.formatMessage())
            ResponseEntity(
                ErrorResponse(
                    ErrorCodes.INVALID_REQUEST_ERROR, INTERNAL_ERROR
                ), HttpStatus.BAD_REQUEST
            )
        }
    }

    @GetMapping("/ledger/{contractIdentifier}")
    fun getContractFromLedger(@PathVariable contractIdentifier: String): ResponseEntity<Any?> {
        logger.info("Getting contract state by contractIdentifier $contractIdentifier")
        return try {
            val asset = contractService.getContractFromLedger(contractIdentifier)
            ResponseEntity(asset, HttpStatus.OK)
        } catch (e: Exception) {
            logger.error(e.formatMessage())
            ResponseEntity(
                ErrorResponse(ErrorCodes.RECORD_NOT_FOUND_ERROR, "$ASSET_FETCH_FAILED $TRY_AGAIN"),
                HttpStatus.NOT_FOUND
            )
        }
    }

    @GetMapping("/{contractId}")
    //@PreAuthorize("hasAnyAuthority('ncr-client', 'ncr-admin')")
    fun getContractById(@PathVariable contractId: String): ResponseEntity<Any?> {
        logger.info("getting contract by id $contractId")
        return try {
            val contract = contractService.getContractById(contractId)
            ResponseEntity(contract, HttpStatus.OK)
        } catch (e: Exception) {
            logger.error(e.formatMessage())
            ResponseEntity(
                ErrorResponse(
                    ErrorCodes.RECORD_NOT_FOUND_ERROR, INTERNAL_ERROR
                ), HttpStatus.NOT_FOUND
            )
        }
    }

    @GetMapping("/{contractId}/history")
    fun listContractActivityHistory(
        @PathVariable contractId: String,
        @RequestParam filterMap: Map<String, String>,
        @RequestParam(defaultValue = "0") page: Int,
        @RequestParam(defaultValue = "100") size: Int
    ): ResponseEntity<Any?> {
        logger.info("getting contract history list")
        return try {
            val pageable: Pageable = PageRequest.of(page, size)
            val contractHistoryPage = contractService.listActivityHistoryByContract(contractId, filterMap, pageable)

            val headers = HttpHeaders()
            headers.add(HEADER_PAGINATION_TOTAL_COUNT, contractHistoryPage.totalElements.toString())
            headers.add(HEADER_PAGINATION_PAGE_COUNT, contractHistoryPage.totalPages.toString())
            ResponseEntity(contractHistoryPage.content, headers, HttpStatus.OK)
        } catch (e: Exception) {
            logger.error(e.formatMessage())
            ResponseEntity(
                ErrorResponse(ErrorCodes.INVALID_REQUEST_ERROR, INTERNAL_ERROR),
                HttpStatus.BAD_REQUEST
            )
        }
    }

}
