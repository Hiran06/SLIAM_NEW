package com.r3.ncr.api.controller

import com.r3.ncr.api.dto.*
import com.r3.ncr.api.extensions.getName
import com.r3.ncr.api.service.ContractService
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
@RequestMapping("/contracts")
class ContractController(private var contractService: ContractService) {

    private val logger: Logger = LoggerFactory.getLogger(ContractController::class.java)

    @PostMapping
    //@PreAuthorize("hasAuthority('ncr_admin')")
    fun createContract(principal: Principal?, @RequestBody contractDto: ContractDto): ResponseEntity<Any?> {
        return try {
            val contractId = contractService.createContract(contractDto.toModel(principal.getName()))
            ResponseEntity(contractService.getContractById(contractId).toContractDto(), HttpStatus.OK)
        } catch (e: DataIntegrityViolationException) {
            ResponseEntity(
                ErrorResponse(
                    ErrorCodes.DUPLICATE_RECORD_ERROR, e.message,
                    (" Cause: " + e.cause) ?: e.message
                ), HttpStatus.INTERNAL_SERVER_ERROR
            )
        } catch (e: Exception) {
            ResponseEntity(
                ErrorResponse(
                    ErrorCodes.UNEXPECTED_SERVER_ERROR, e.message,
                    (" Cause: " + e.cause) ?: e.message
                ), HttpStatus.INTERNAL_SERVER_ERROR
            )
        }
    }

    @PostMapping("/{contractId}/docs")
    //@PreAuthorize("hasAuthority('ncr_admin')")
    fun addContractDocs(principal: Principal?): ResponseEntity<Any?> {
        return try {
            ResponseEntity(null, HttpStatus.OK)
        } catch (e: DataIntegrityViolationException) {
            ResponseEntity(
                ErrorResponse(
                    ErrorCodes.DUPLICATE_RECORD_ERROR, e.message,
                    (" Cause: " + e.cause) ?: e.message
                ), HttpStatus.INTERNAL_SERVER_ERROR
            )
        } catch (e: Exception) {
            ResponseEntity(
                ErrorResponse(
                    ErrorCodes.UNEXPECTED_SERVER_ERROR, e.message,
                    (" Cause: " + e.cause) ?: e.message
                ), HttpStatus.INTERNAL_SERVER_ERROR
            )
        }
    }

    @GetMapping
    //@PreAuthorize("hasAuthority('ncr_admin')")
    fun listActiveContract(
        @RequestParam(defaultValue = "0") page: Int,
        @RequestParam(defaultValue = "50") size: Int
    ): ResponseEntity<Any?> {
        logger.info("getting active contract list")
        return try {
            val pageable: Pageable = PageRequest.of(page, size)
            val contractPage = contractService.listActiveContract(pageable)

            val headers = HttpHeaders()
            headers.add("X-Total-Count", contractPage.totalElements.toString())
            headers.add("X-PAGE-Count", contractPage.totalPages.toString())
            ResponseEntity(contractPage.content.map { it.toContractDto() }.toMutableList(), headers, HttpStatus.OK)
        } catch (e: Exception) {
            ResponseEntity(
                ErrorResponse(
                    ErrorCodes.INVALID_REQUEST_ERROR, e.message,
                    (" Cause: " + e.cause) ?: e.message
                ), HttpStatus.BAD_REQUEST
            )
        }
    }

    @GetMapping("/findByCustomer")
    //@PreAuthorize("hasAuthority('ncr_admin')")
    fun findByCustomer(
        @RequestParam customer: String,
        @RequestParam(defaultValue = "0") page: Int,
        @RequestParam(defaultValue = "50") size: Int
    ): ResponseEntity<Any?> {
        logger.info("getting active contract list belonging to Customer")
        return try {
            val pageable: Pageable = PageRequest.of(page, size)
            val contractPage = contractService.getContractByCustomer(customer, pageable)

            val headers = HttpHeaders()
            headers.add("X-Total-Count", contractPage.totalElements.toString())
            headers.add("X-PAGE-Count", contractPage.totalPages.toString())
            ResponseEntity(contractPage.content.map { it.toContractDto() }.toMutableList(), headers, HttpStatus.OK)
        } catch (e: Exception) {
            ResponseEntity(
                ErrorResponse(
                    ErrorCodes.INVALID_REQUEST_ERROR, e.message,
                    (" Cause: " + e.cause) ?: e.message
                ), HttpStatus.BAD_REQUEST
            )
        }
    }

    @GetMapping("/{contractId}")
    //@PreAuthorize("hasAuthority('ncr_admin')")
    fun getContractById(@PathVariable contractId: String): ResponseEntity<Any?> {
        logger.info("getting contract by id $contractId")
        return try {
            val contract = contractService.getContractById(contractId)
            ResponseEntity(contract.toContractDto(), HttpStatus.OK)
        } catch (e: Exception) {
            ResponseEntity(
                ErrorResponse(
                    ErrorCodes.RECORD_NOT_FOUND_ERROR, e.message,
                    (" Cause: " + e.cause) ?: e.message
                ), HttpStatus.NOT_FOUND
            )
        }
    }

    @PutMapping("/{contractId}")
    //@PreAuthorize("hasAuthority('ncr_admin')")
    fun updateContract(
        principal: Principal?,
        @PathVariable contractId: String,
        @RequestBody contractDto: ContractDto
    ): ResponseEntity<Any?> {
        logger.info("Updating contract by id $contractId")
        return try {

            val contract = contractService.updateContract(contractId, contractDto.toModel(principal.getName()))
            ResponseEntity(contract.toContractDto(), HttpStatus.OK)
        } catch (ex: Exception) {
            when (ex) {
                is IllegalAccessException, is IllegalStateException, is JpaObjectRetrievalFailureException -> {
                    ResponseEntity(
                        ErrorResponse(ErrorCodes.RECORD_NOT_FOUND_ERROR, ex.message, " Cause: " + ex.cause),
                        HttpStatus.NOT_FOUND
                    )
                }

                else -> ResponseEntity(
                    ErrorResponse(
                        ErrorCodes.INVALID_REQUEST_ERROR,
                        ex.message,
                        " Cause: " + ex.cause
                    ), HttpStatus.BAD_REQUEST
                )
            }
        }
    }

    @DeleteMapping("/{contractId}")
    //@PreAuthorize("hasAuthority('ncr_admin')")
    fun deleteContractById(principal: Principal?, @PathVariable contractId: String): ResponseEntity<Any> {
        logger.info("Deleting contract by id $contractId")
        return try {
            contractService.deleteContract(contractId)
            ResponseEntity("Contract deleted by id $contractId", HttpStatus.OK)
        } catch (ex: Exception) {
            when (ex) {
                is IllegalAccessException, is IllegalStateException, is JpaObjectRetrievalFailureException -> {
                    ResponseEntity(
                        ErrorResponse(ErrorCodes.RECORD_NOT_FOUND_ERROR, ex.message, " Cause: " + ex.cause),
                        HttpStatus.NOT_FOUND
                    )
                }

                else -> ResponseEntity(
                    ErrorResponse(
                        ErrorCodes.INVALID_REQUEST_ERROR,
                        ex.message,
                        " Cause: " + ex.cause
                    ), HttpStatus.BAD_REQUEST
                )
            }
        }
    }

    @DeleteMapping("/{contractId}/docs/{documentId}")
    //@PreAuthorize("hasAuthority('ncr_admin')")
    fun deleteContractDocs(
        principal: Principal?,
        @PathVariable contractId: String,
        @PathVariable documentId: String
    ): ResponseEntity<Any> {
        logger.info("Deleting contractDoc by id $documentId")
        return try {
            //TODO:: Logic to delete ContractDoc by Id


            ResponseEntity("Contract deleted by id $contractId", HttpStatus.OK)
        } catch (ex: Exception) {
            when (ex) {
                is IllegalAccessException, is IllegalStateException, is JpaObjectRetrievalFailureException -> {
                    ResponseEntity(
                        ErrorResponse(ErrorCodes.RECORD_NOT_FOUND_ERROR, ex.message, " Cause: " + ex.cause),
                        HttpStatus.NOT_FOUND
                    )
                }

                else -> ResponseEntity(
                    ErrorResponse(
                        ErrorCodes.INVALID_REQUEST_ERROR,
                        ex.message,
                        " Cause: " + ex.cause
                    ), HttpStatus.BAD_REQUEST
                )
            }
        }
    }

    @PatchMapping("/{contractId}/accept")
    //@PreAuthorize("hasAuthority('ncr_admin')")
    fun accept(@PathVariable contractId: String): ResponseEntity<Any?> {
        logger.info("Accept Contract by id $contractId")
        return try {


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

    @PatchMapping("/{assetId}/reject")
    //@PreAuthorize("hasAuthority('ncr_admin')")
    fun reject(@PathVariable contractId: String): ResponseEntity<Any?> {
        logger.info("Reject Contract by id $contractId")
        return try {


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

    @PostMapping("/{contractId}/services")
    //@PreAuthorize("hasAuthority('ncr_admin')")
    fun createContractservice(
        principal: Principal?,
        @RequestBody contractserviceDto: ContractServiceDto
    ): ResponseEntity<Any?> {
        return try {
            val contractserviceId =
                contractService.createContractService(contractserviceDto.toModel(principal.getName()))
            ResponseEntity(
                contractService.getContractServiceById(contractserviceId).toContractserviceDto(),
                HttpStatus.OK
            )
        } catch (e: DataIntegrityViolationException) {
            ResponseEntity(
                ErrorResponse(
                    ErrorCodes.DUPLICATE_RECORD_ERROR, e.message,
                    (" Cause: " + e.cause) ?: e.message
                ), HttpStatus.INTERNAL_SERVER_ERROR
            )
        } catch (e: Exception) {
            ResponseEntity(
                ErrorResponse(
                    ErrorCodes.UNEXPECTED_SERVER_ERROR, e.message,
                    (" Cause: " + e.cause) ?: e.message
                ), HttpStatus.INTERNAL_SERVER_ERROR
            )
        }
    }

    @GetMapping("/{contractId}/services")
    //@PreAuthorize("hasAuthority('ncr_admin')")
    fun listActiveContractService(): ResponseEntity<Any?> {
        logger.info("getting active contract service list")
        return try {
            val contractServiceList = contractService.listActiveContractService()
            ResponseEntity(contractServiceList.map { it.toContractserviceDto() }.toMutableList(), HttpStatus.OK)
        } catch (e: Exception) {
            ResponseEntity(
                ErrorResponse(
                    ErrorCodes.INVALID_REQUEST_ERROR, e.message,
                    (" Cause: " + e.cause) ?: e.message
                ), HttpStatus.BAD_REQUEST
            )
        }
    }

    @GetMapping("/services/{serviceId}")
    //@PreAuthorize("hasAuthority('ncr_admin')")
    fun getContractserviceById(@PathVariable serviceId: String): ResponseEntity<Any?> {
        logger.info("getting Service by id $serviceId")
        return try {
            val contractService = contractService.getContractServiceById(serviceId)
            ResponseEntity(contractService.toContractserviceDto(), HttpStatus.OK)
        } catch (e: Exception) {
            ResponseEntity(
                ErrorResponse(
                    ErrorCodes.RECORD_NOT_FOUND_ERROR, e.message,
                    (" Cause: " + e.cause) ?: e.message
                ), HttpStatus.NOT_FOUND
            )
        }
    }

    @PutMapping("/{contractId}/services/{serviceId}")
    //@PreAuthorize("hasAuthority('ncr_admin')")
    fun updateContract(
        principal: Principal?,
        @PathVariable serviceId: String,
        @RequestBody contractserviceDto: ContractServiceDto
    ): ResponseEntity<Any?> {
        logger.info("Updating contract by id $serviceId")
        return try {
            val contractService =
                contractService.updateContractService(serviceId, contractserviceDto.toModel(principal.getName()))
            ResponseEntity(contractService.toContractserviceDto(), HttpStatus.OK)
        } catch (ex: Exception) {
            when (ex) {
                is IllegalAccessException, is IllegalStateException, is JpaObjectRetrievalFailureException -> {
                    ResponseEntity(
                        ErrorResponse(ErrorCodes.RECORD_NOT_FOUND_ERROR, ex.message, " Cause: " + ex.cause),
                        HttpStatus.NOT_FOUND
                    )
                }

                else -> ResponseEntity(
                    ErrorResponse(
                        ErrorCodes.INVALID_REQUEST_ERROR,
                        ex.message,
                        " Cause: " + ex.cause
                    ), HttpStatus.BAD_REQUEST
                )
            }
        }
    }

    @PatchMapping("/{contractId}/services/{serviceId}/accept")
    //@PreAuthorize("hasAuthority('ncr_admin')")
    fun accept(@PathVariable contractId: String, @PathVariable serviceId: String): ResponseEntity<Any?> {
        logger.info("Accept Service: $serviceId")
        return try {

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

    @PatchMapping("/{contractId}/services/{serviceId}/reject")
    //@PreAuthorize("hasAuthority('ncr_admin')")
    fun reject(@PathVariable contractId: String, @PathVariable serviceId: String): ResponseEntity<Any?> {
        logger.info("Reject Service by id $serviceId")
        return try {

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

    @DeleteMapping("/{contractId}/services/{serviceId}")
    //@PreAuthorize("hasAuthority('ncr_admin')")
    fun deleteContractserviceById(principal: Principal?, @PathVariable serviceId: String): ResponseEntity<Any> {
        logger.info("Deleting service by id $serviceId")
        return try {
            contractService.deleteContractService(serviceId)
            ResponseEntity("Contract Service deleted by id $serviceId", HttpStatus.OK)
        } catch (ex: Exception) {
            when (ex) {
                is IllegalAccessException, is IllegalStateException, is JpaObjectRetrievalFailureException -> {
                    ResponseEntity(
                        ErrorResponse(ErrorCodes.RECORD_NOT_FOUND_ERROR, ex.message, " Cause: " + ex.cause),
                        HttpStatus.NOT_FOUND
                    )
                }

                else -> ResponseEntity(
                    ErrorResponse(
                        ErrorCodes.INVALID_REQUEST_ERROR,
                        ex.message,
                        " Cause: " + ex.cause
                    ), HttpStatus.BAD_REQUEST
                )
            }
        }
    }

}
