package com.r3.ncr.api.controller

import com.r3.ncr.api.dto.*
import com.r3.ncr.api.extensions.getName
import com.r3.ncr.api.service.ContractDocService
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
@RequestMapping("/contract-docs")
class ContractDocController(private var contractDocService: ContractDocService) {

    private val logger: Logger = LoggerFactory.getLogger(ContractDocController::class.java)

    @PostMapping
    //@PreAuthorize("hasAuthority('ncr')")
    fun createContractDoc(principal: Principal?, @RequestBody contractDocDto: ContractDocDto): ResponseEntity<Any?> {
        return try {
            val contractDocId = contractDocService.createContractDoc(contractDocDto.toModel(principal.getName()))
            ResponseEntity(contractDocService.getContractDocById(contractDocId).toContractDocDto(), HttpStatus.OK)
        } catch (e: DataIntegrityViolationException) {
            ResponseEntity(ErrorResponse(ErrorCodes.DUPLICATE_RECORD_ERROR, e.message ," Cause: "+ e.cause ?: e.message), HttpStatus.INTERNAL_SERVER_ERROR)
        } catch (e: Exception) {
            ResponseEntity(ErrorResponse(ErrorCodes.UNEXPECTED_SERVER_ERROR, e.message ," Cause: "+ e.cause ?: e.message), HttpStatus.INTERNAL_SERVER_ERROR)
        }
    }

    @GetMapping
    //@PreAuthorize("hasAuthority('ncr')")
    fun listActiveContractDoc(): ResponseEntity<Any?> {
        logger.info("getting active contractDoc list")
        return try {
            val contractDocList = contractDocService.listActiveContractDoc()
            ResponseEntity(contractDocList.map { it.toContractDocDto() }.toMutableList(), HttpStatus.OK)
        }  catch(e: Exception){
            ResponseEntity(ErrorResponse(ErrorCodes.INVALID_REQUEST_ERROR, e.message ," Cause: "+ e.cause ?: e.message), HttpStatus.BAD_REQUEST)
        }
    }

    @GetMapping("/findByContract")
    //@PreAuthorize("hasAuthority('ncr')")
    fun findContractDocByContractId(@RequestParam contract: String): ResponseEntity<Any?> {
        logger.info("getting active contractDoc list belonging to Contract")
        return try {
            val contractDocList = contractDocService.getContractDocByContractId(contract)
            ResponseEntity(contractDocList.map { it.toContractDocDto() }.toMutableList(), HttpStatus.OK)
        } catch(e: Exception){
            ResponseEntity(ErrorResponse(ErrorCodes.INVALID_REQUEST_ERROR, e.message ," Cause: "+ e.cause ?: e.message), HttpStatus.BAD_REQUEST)
        }
    }

    @GetMapping("/{contractDocId}")
    //@PreAuthorize("hasAuthority('ncr')")
    fun getContractDocById(@PathVariable contractDocId: String): ResponseEntity<Any?> {
        logger.info("getting contractDoc by id $contractDocId")
        return try {
            val contractDoc = contractDocService.getContractDocById(contractDocId)
            ResponseEntity(contractDoc, HttpStatus.OK)
        } catch (e: Exception) {
            ResponseEntity(ErrorResponse(ErrorCodes.RECORD_NOT_FOUND_ERROR, e.message ," Cause: "+ e.cause ?: e.message), HttpStatus.NOT_FOUND)
        }
    }

    @PutMapping("/{contractDocId}")
    //@PreAuthorize("hasAuthority('ncr')")
    fun updateContractDoc(principal: Principal?, @PathVariable contractDocId: String, @RequestBody contractDocDto: ContractDocDto): ResponseEntity<Any?> {
        logger.info("Updating contractDoc by id $contractDocId")
        return try {
            val contractDoc = contractDocService.updateContractDoc(contractDocId, contractDocDto.toModel(principal.getName()))
            ResponseEntity(contractDoc, HttpStatus.OK)
        } catch (ex: Exception) {
            when(ex) {
                is IllegalAccessException, is IllegalStateException , is JpaObjectRetrievalFailureException-> {
                    ResponseEntity(ErrorResponse(ErrorCodes.RECORD_NOT_FOUND_ERROR, ex.message ," Cause: "+ ex.cause), HttpStatus.NOT_FOUND)
                }
                else-> ResponseEntity(ErrorResponse(ErrorCodes.INVALID_REQUEST_ERROR, ex.message ," Cause: "+ ex.cause), HttpStatus.BAD_REQUEST)
            }
        }
    }

    @DeleteMapping("/{contractDocId}")
    //@PreAuthorize("hasAuthority('ncr')")
    fun deleteContractDocById(principal: Principal?, @PathVariable contractDocId: String): ResponseEntity<Any> {
        logger.info("Deleting contractDoc by id $contractDocId")
        return try {
            contractDocService.deleteContractDoc(contractDocId)
            ResponseEntity("ContractDoc deleted by id $contractDocId", HttpStatus.OK)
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
