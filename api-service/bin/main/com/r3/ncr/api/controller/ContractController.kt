package com.r3.ncr.api.controller

import com.r3.ncr.api.dto.*
import com.r3.ncr.api.extensions.getName
import com.r3.ncr.api.service.ContractService
import org.slf4j.Logger
import org.slf4j.LoggerFactory
import org.springframework.dao.DataIntegrityViolationException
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
    //@PreAuthorize("hasAuthority('ncr')")
    fun createContract(principal: Principal?, @RequestBody contractDto: ContractDto): ResponseEntity<Any?> {
        return try {
            val contractId = contractService.createContract(contractDto.toModel(principal.getName()))
            ResponseEntity(contractService.getContractById(contractId).toContractDto(), HttpStatus.OK)
        } catch (e: DataIntegrityViolationException) {
            ResponseEntity(ErrorResponse(ErrorCodes.DUPLICATE_RECORD_ERROR, e.message ," Cause: "+ e.cause ?: e.message), HttpStatus.INTERNAL_SERVER_ERROR)
        } catch (e: Exception) {
            ResponseEntity(ErrorResponse(ErrorCodes.UNEXPECTED_SERVER_ERROR, e.message ," Cause: "+ e.cause ?: e.message), HttpStatus.INTERNAL_SERVER_ERROR)
        }
    }

    @GetMapping
    //@PreAuthorize("hasAuthority('ncr')")
    fun listActiveContract(): ResponseEntity<Any?> {
        logger.info("getting active contract list")
        return try {
            val contractList = contractService.listActiveContract()
            ResponseEntity(contractList.map{it.toContractDto()}.toMutableList(), HttpStatus.OK)
        } catch (e: Exception) {
            ResponseEntity(ErrorResponse(ErrorCodes.INVALID_REQUEST_ERROR, e.message ," Cause: "+ e.cause ?: e.message), HttpStatus.BAD_REQUEST)
        }
    }

    @GetMapping("/findByCustomer")
    //@PreAuthorize("hasAuthority('ncr')")
    fun findByCustomer(@RequestParam customer: String): ResponseEntity<Any?> {
        logger.info("getting active contract list belonging to Customer")
        return try {
            val contractList = contractService.getContractByCustomer(customer)
            ResponseEntity(contractList.map { it.toContractDto() }.toMutableList(), HttpStatus.OK)
        } catch (e: Exception) {
            ResponseEntity(ErrorResponse(ErrorCodes.INVALID_REQUEST_ERROR, e.message ," Cause: "+ e.cause ?: e.message), HttpStatus.BAD_REQUEST)
        }
    }

    @GetMapping("/{contractId}")
    //@PreAuthorize("hasAuthority('ncr')")
    fun getContractById(@PathVariable contractId: String): ResponseEntity<Any?> {
        logger.info("getting contract by id $contractId")
        return try {
            val contract = contractService.getContractById(contractId)
            ResponseEntity(contract.toContractDto(), HttpStatus.OK)
        } catch (e: Exception) {
            ResponseEntity(ErrorResponse(ErrorCodes.RECORD_NOT_FOUND_ERROR, e.message ," Cause: "+ e.cause ?: e.message), HttpStatus.NOT_FOUND)
        }
    }

    @PutMapping("/{contractId}")
    //@PreAuthorize("hasAuthority('ncr')")
    fun updateContract(principal: Principal?, @PathVariable contractId: String, @RequestBody contractDto: ContractDto): ResponseEntity<Any?> {
        logger.info("Updating contract by id $contractId")
        return try {
            val contract = contractService.updateContract(contractId, contractDto.toModel(principal.getName()))
            ResponseEntity(contract.toContractDto(), HttpStatus.OK)
        } catch (ex: Exception) {
            when(ex) {
                is IllegalAccessException, is IllegalStateException , is JpaObjectRetrievalFailureException-> {
                    ResponseEntity(ErrorResponse(ErrorCodes.RECORD_NOT_FOUND_ERROR, ex.message ," Cause: "+ ex.cause), HttpStatus.NOT_FOUND)
                }
                else-> ResponseEntity(ErrorResponse(ErrorCodes.INVALID_REQUEST_ERROR, ex.message ," Cause: "+ ex.cause), HttpStatus.BAD_REQUEST)
            }
        }
    }

    @DeleteMapping("/{contractId}")
    //@PreAuthorize("hasAuthority('ncr')")
    fun deleteContractById(principal: Principal?, @PathVariable contractId: String): ResponseEntity<Any> {
        logger.info("Deleting contract by id $contractId")
        return try {
            contractService.deleteContract(contractId)
            ResponseEntity("Contract deleted by id $contractId", HttpStatus.OK)
        } catch (ex: Exception) {
            when(ex) {
                is IllegalAccessException, is IllegalStateException , is JpaObjectRetrievalFailureException-> {
                    ResponseEntity(ErrorResponse(ErrorCodes.RECORD_NOT_FOUND_ERROR, ex.message ," Cause: "+ ex.cause), HttpStatus.NOT_FOUND)
                }
                else-> ResponseEntity(ErrorResponse(ErrorCodes.INVALID_REQUEST_ERROR, ex.message ," Cause: "+ ex.cause), HttpStatus.BAD_REQUEST)
            }
        }
    }

}
