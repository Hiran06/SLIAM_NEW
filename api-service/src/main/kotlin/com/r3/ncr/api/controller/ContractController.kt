package com.r3.ncr.api.controller

import com.r3.ncr.api.dto.*
import com.r3.ncr.api.extensions.getName
import com.r3.ncr.api.service.AssetService
import com.r3.ncr.api.service.ContractService
import org.slf4j.Logger
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Value
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.data.domain.PageRequest
import org.springframework.data.domain.Pageable
import org.springframework.http.HttpHeaders
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.orm.jpa.JpaObjectRetrievalFailureException
import org.springframework.web.bind.annotation.*
import java.security.Principal
import java.util.*


@RestController
@RequestMapping("/contracts")
class ContractController(private val contractService: ContractService,
                         private val assetService: AssetService) {

    private val logger: Logger = LoggerFactory.getLogger(ContractController::class.java)

    @Value("\${uploads-dir}")
    private val downloadDir = "uploads"

    @PostMapping
    fun createContract(principal: Principal?, @RequestBody contractDto: ContractDto): ResponseEntity<Any?> {
        return try {
            val contractId = contractService.createContract(contractDto, principal.getName())
            ResponseEntity(contractService.getContractById(contractId).toContractDto(), HttpStatus.OK)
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
                    ErrorCodes.UNEXPECTED_SERVER_ERROR, e.message,
                    (" Cause: " + e.cause + " "+e.cause?.cause) ?: e.message
                ), HttpStatus.INTERNAL_SERVER_ERROR
            )
        }
    }

    @GetMapping
    fun listActiveContract(
        @RequestParam paramMap: Map<String, String>,
        @RequestParam(defaultValue = "0") page: Int,
        @RequestParam(defaultValue = "50") size: Int
    ): ResponseEntity<Any?> {
        logger.info("getting active contract list")
        return try {
            val pageable: Pageable = PageRequest.of(page, size)
            val contractPage = contractService.listActiveContract(paramMap, pageable)

            val headers = HttpHeaders()
            headers.add("X-Total-Count", contractPage.totalElements.toString())
            headers.add("X-PAGE-Count", contractPage.totalPages.toString())
            ResponseEntity(contractPage.content.map { it.toContractDto() }.toMutableList(), headers, HttpStatus.OK)
        } catch (e: Exception) {
            ResponseEntity(
                ErrorResponse(
                    ErrorCodes.INVALID_REQUEST_ERROR, e.message,
                    (" Cause: " + e.cause + " "+e.cause?.cause) ?: e.message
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
                    ErrorCodes.RECORD_NOT_FOUND_ERROR, e.message,
                    (" Cause: " + e.cause + " "+e.cause?.cause) ?: e.message
                ), HttpStatus.NOT_FOUND
            )
        }
    }

    @PutMapping("/{contractId}")
    //@PreAuthorize("hasAnyAuthority('ncr-client', 'ncr-admin')")
    fun updateContract(
        principal: Principal?,
        @PathVariable contractId: String,
        @RequestBody contractDto: ContractDto
    ): ResponseEntity<Any?> {
        logger.info("Updating contract by id $contractId")
        return try {
            val proposalId = contractService.proposeUpdate(contractId, contractDto, principal.getName())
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

    @PatchMapping("/{contractId}/proposal/{proposalId}/accept")
    //@PreAuthorize("hasAnyAuthority('ncr-client', 'ncr-admin')")
    fun accept( principal: Principal?,
                @PathVariable contractId: String,
               @PathVariable proposalId: String): ResponseEntity<Any?> {
        logger.info("Accept Contract by id $contractId & proposal Id $proposalId")
        return try {
            contractService.acceptContractProposal(contractId, proposalId, principal.getName())
            ResponseEntity(proposalId, HttpStatus.OK)
        } catch (e: Exception) {
            ResponseEntity(
                ErrorResponse(
                    ErrorCodes.RECORD_NOT_FOUND_ERROR, e.message,
                    (" Cause: " + e.cause + " "+e.cause?.cause) ?: e.message
                ), HttpStatus.NOT_FOUND
            )
        }
    }

    @PatchMapping("/{contractId}/proposal/{proposalId}/reject")
    //@PreAuthorize("hasAnyAuthority('ncr-client', 'ncr-admin')")
    fun reject(principal: Principal?,
               @PathVariable contractId: String,
               @PathVariable proposalId: String,
               @RequestBody contractDto: ContractDto): ResponseEntity<Any?> {
        logger.info("Reject Contract by id $contractId")
        return try {
            contractService.rejectUpdateProposal(contractId, proposalId, principal.getName(), contractDto.proposalRejectionReason)
            ResponseEntity(proposalId, HttpStatus.OK)
        } catch (e: Exception) {
            ResponseEntity(
                ErrorResponse(
                    ErrorCodes.RECORD_NOT_FOUND_ERROR, e.message,
                    (" Cause: " + e.cause + " "+e.cause?.cause) ?: e.message
                ), HttpStatus.NOT_FOUND
            )
        }
    }

    @DeleteMapping("/{contractId}")
    //@PreAuthorize("hasAnyAuthority('ncr-client', 'ncr-admin')")
    fun deleteContractById(principal: Principal?, @PathVariable contractId: String): ResponseEntity<Any> {
        logger.info("Deleting contract by id $contractId")
        return try {
            contractService.deleteContract(contractId)
            ResponseEntity("Contract deleted by id $contractId", HttpStatus.OK)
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
