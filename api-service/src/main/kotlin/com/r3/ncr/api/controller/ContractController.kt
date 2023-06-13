package com.r3.ncr.api.controller

import com.r3.ncr.api.dto.*
import com.r3.ncr.api.extensions.formatMessage
import com.r3.ncr.api.service.AssetService
import com.r3.ncr.api.service.ContractService
import org.slf4j.Logger
import org.slf4j.LoggerFactory
import org.springframework.data.domain.PageRequest
import org.springframework.data.domain.Pageable
import org.springframework.http.HttpHeaders
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.*
import java.util.*


@RestController
@RequestMapping("/contracts")
class ContractController(private val contractService: ContractService,
                         private val assetService: AssetService) {

    private val logger: Logger = LoggerFactory.getLogger(ContractController::class.java)

    @GetMapping
    fun listActiveContract(
        @RequestParam paramMap: Map<String, String>,
        @RequestParam(defaultValue = "0") page: Int,
        @RequestParam(defaultValue = "50") size: Int
    ): ResponseEntity<Any?> {
        logger.info("getting active contract list")
        return try {
            val pageable: Pageable = PageRequest.of(page, size)
            val contractPage = contractService.listContract(paramMap, pageable)

            val headers = HttpHeaders()
            headers.add("X-Total-Count", contractPage.totalElements.toString())
            headers.add("X-PAGE-Count", contractPage.totalPages.toString())
            ResponseEntity(contractPage.content.map { it.toContractDto() }.toMutableList(), headers, HttpStatus.OK)
        } catch (e: Exception) {
            ResponseEntity(
                ErrorResponse(
                    ErrorCodes.INVALID_REQUEST_ERROR, e.message,e.formatMessage()
                ), HttpStatus.BAD_REQUEST
            )
        }
    }

    @GetMapping("/{contractId}")
    //@PreAuthorize("hasAnyAuthority('ncr-client', 'ncr-admin')")
    fun getContractById(@PathVariable contractId: String): ResponseEntity<Any?> {
        logger.info("getting contract by id $contractId")
        return try {
            val contract = contractService.getContractById(contractId)
            ResponseEntity(contract.toContractDto(), HttpStatus.OK )
        } catch (e: Exception) {
            ResponseEntity(
                ErrorResponse(
                    ErrorCodes.RECORD_NOT_FOUND_ERROR, e.message,e.formatMessage()
                ), HttpStatus.NOT_FOUND
            )
        }
    }

    @GetMapping("/{contractId}/history")
    fun listContractActivityHistory(@PathVariable contractId: String,
                                 @RequestParam filterMap: Map<String, String>,
                                 @RequestParam(defaultValue = "0") page: Int,
                                 @RequestParam(defaultValue = "100") size: Int): ResponseEntity<Any?> {
        logger.info("getting contract history list")
        return try {
            val contractHistoryList = contractService.listActivityHistoryByContract(contractId, filterMap)
            ResponseEntity(contractHistoryList, HttpStatus.OK)
        } catch (e: Exception) {
            ResponseEntity(ErrorResponse(ErrorCodes.INVALID_REQUEST_ERROR, e.message,e.formatMessage()), HttpStatus.BAD_REQUEST)
        }
    }

}
