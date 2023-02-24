package com.r3.ncr.api.controller

import com.r3.ncr.api.dto.*
import com.r3.ncr.api.extensions.getName
import com.r3.ncr.api.service.ContractserviceService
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
@RequestMapping("/services")
class ContractserviceController(private var contractserviceService: ContractserviceService) {

    private val logger: Logger = LoggerFactory.getLogger(ContractserviceController::class.java)

    @PostMapping
    //@PreAuthorize("hasAuthority('ncr')")
    fun createContractservice(principal: Principal?, @RequestBody contractserviceDto: ContractserviceDto): ResponseEntity<Any?> {
        return try {
            val contractserviceId = contractserviceService.createContractservice (contractserviceDto.toModel(principal.getName()))
            ResponseEntity(contractserviceService.getContractserviceById (contractserviceId).toContractserviceDto(), HttpStatus.OK)
        } catch (e: DataIntegrityViolationException) {
            ResponseEntity(ErrorResponse(ErrorCodes.DUPLICATE_RECORD_ERROR, e.message ," Cause: "+ e.cause ?: e.message), HttpStatus.INTERNAL_SERVER_ERROR)
        } catch (e: Exception) {
            ResponseEntity(ErrorResponse(ErrorCodes.UNEXPECTED_SERVER_ERROR, e.message ," Cause: "+ e.cause ?: e.message), HttpStatus.INTERNAL_SERVER_ERROR)
        }
    }

    @GetMapping
    //@PreAuthorize("hasAuthority('ncr')")
    fun listActiveContractService(): ResponseEntity<Any?> {
        logger.info("getting active contract service list")
        return try {
            val contractServiceList = contractserviceService.listActiveContractservice()
            ResponseEntity(contractServiceList.map { it.toContractserviceDto() }.toMutableList(), HttpStatus.OK)
        } catch (e: Exception) {
            ResponseEntity(ErrorResponse(ErrorCodes.INVALID_REQUEST_ERROR, e.message ," Cause: "+ e.cause ?: e.message), HttpStatus.BAD_REQUEST)
        }
    }

    @GetMapping("/findByContract")
    //@PreAuthorize("hasAuthority('ncr')")
    fun findServiceByContract(@RequestParam contract: String): ResponseEntity<Any?> {
        logger.info("getting active contractService list belonging to Contract")
        return try {
            val contractServiceList = contractserviceService.findByContractId(contract)
            ResponseEntity(contractServiceList.map { it.toContractserviceDto() }.toMutableList(), HttpStatus.OK)
        } catch (e: Exception) {
            ResponseEntity(ErrorResponse(ErrorCodes.INVALID_REQUEST_ERROR, e.message ," Cause: "+ e.cause ?: e.message), HttpStatus.BAD_REQUEST)
        }
    }

    @GetMapping("/{contractserviceId}")
    //@PreAuthorize("hasAuthority('ncr')")
    fun getContractserviceById(@PathVariable contractserviceId: String): ResponseEntity<Any?> {
        logger.info("getting contractservice by id $contractserviceId")
        return try {
            val contractService = contractserviceService.getContractserviceById(contractserviceId)
            ResponseEntity(contractService.toContractserviceDto(), HttpStatus.OK)
        } catch (e: Exception) {
            ResponseEntity(ErrorResponse(ErrorCodes.RECORD_NOT_FOUND_ERROR, e.message ," Cause: "+ e.cause ?: e.message), HttpStatus.NOT_FOUND)
        }
    }

    @PutMapping("/{contractserviceId}")
    //@PreAuthorize("hasAuthority('ncr')")
    fun updateContract(principal: Principal?, @PathVariable contractserviceId: String, @RequestBody contractserviceDto: ContractserviceDto): ResponseEntity<Any?> {
        logger.info("Updating contract by id $contractserviceId")
        return try {
            val contractService = contractserviceService.updateContractservice(contractserviceId, contractserviceDto.toModel(principal.getName()))
            ResponseEntity(contractService.toContractserviceDto(), HttpStatus.OK)
        } catch (ex: Exception) {
            when(ex) {
                is IllegalAccessException, is IllegalStateException , is JpaObjectRetrievalFailureException-> {
                    ResponseEntity(ErrorResponse(ErrorCodes.RECORD_NOT_FOUND_ERROR, ex.message ," Cause: "+ ex.cause), HttpStatus.NOT_FOUND)
                }
                else-> ResponseEntity(ErrorResponse(ErrorCodes.INVALID_REQUEST_ERROR, ex.message ," Cause: "+ ex.cause), HttpStatus.BAD_REQUEST)
            }
        }
    }

    @DeleteMapping("/{contractserviceId}")
    //@PreAuthorize("hasAuthority('ncr')")
    fun deleteContractserviceById(principal: Principal?, @PathVariable contractserviceId: String): ResponseEntity<Any> {
        logger.info("Deleting contract by id $contractserviceId")
        return try {
            contractserviceService.deleteContractservice(contractserviceId)
            ResponseEntity("Contract Service deleted by id $contractserviceId", HttpStatus.OK)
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
