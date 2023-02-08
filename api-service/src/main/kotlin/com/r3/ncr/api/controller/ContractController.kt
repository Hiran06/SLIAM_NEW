package com.r3.ncr.api.controller

import com.r3.ncr.api.dto.ContractDto
import com.r3.ncr.api.dto.toContractDto
import com.r3.ncr.api.dto.toModel
import com.r3.ncr.api.service.ContractService
import org.slf4j.Logger
import org.slf4j.LoggerFactory
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.orm.jpa.JpaObjectRetrievalFailureException
import org.springframework.web.bind.annotation.*
import java.util.NoSuchElementException

@RestController
@RequestMapping("/v1/contracts")
class ContractController(private var contractService: ContractService) {

    private val logger: Logger = LoggerFactory.getLogger(ContractController::class.java)

    @PostMapping
    //@PreAuthorize("hasAuthority('ncr')")
    fun createContract(@RequestBody contractDto: ContractDto): ResponseEntity<Any?> {
        val contractId = contractService.createContract(contractDto.toModel("0"))
        return try {
            ResponseEntity(contractId, HttpStatus.OK)
        } catch (e: DataIntegrityViolationException) {
            ResponseEntity(HttpStatus.BAD_REQUEST)
        }
    }

    @GetMapping
    fun listActiveContract(): ResponseEntity<List<ContractDto>?> {
        logger.info("getting active contract list")
        return try {
            val contractList = contractService.listActiveContract()
            ResponseEntity(contractList.map{it.toContractDto()}.toMutableList(), HttpStatus.OK)
        } catch (e: Exception) {
            ResponseEntity(HttpStatus.BAD_REQUEST)
        }
    }

    @GetMapping("/findByCustomer?customer-id={customerId}")
    fun findByCustomer(customerId: String): ResponseEntity<List<Any>?> {
        logger.info("getting active contract list belonging to Contract")
        return try {
            val contractList = contractService.getContractByCustomerId(customerId)
            ResponseEntity(contractList, HttpStatus.OK)
        } catch (e: Exception) {
            ResponseEntity(HttpStatus.BAD_REQUEST)
        }
    }

    @GetMapping("/{contractId}")
    fun getContractById(@PathVariable contractId: String): ResponseEntity<Any?> {
        logger.info("getting contract by id $contractId")
        return try {
            val contract = contractService.getContractById(contractId)
            ResponseEntity(contract, HttpStatus.OK)
        } catch (e: JpaObjectRetrievalFailureException ) {
            ResponseEntity(HttpStatus.NOT_FOUND)
        }catch (e: NoSuchElementException ) {
            ResponseEntity(HttpStatus.NOT_FOUND)
        }catch (e: Exception) {
            ResponseEntity(HttpStatus.BAD_REQUEST)
        }
    }

    @PutMapping("/{contractId}")
    fun updateContract(@PathVariable contractId: String, @RequestBody contractDto: ContractDto): ResponseEntity<Any?> {
        logger.info("Updating contract by id $contractId")
        val contract = contractService.updateContract(contractId, contractDto.toModel("0"))
        return try {
            ResponseEntity(contract, HttpStatus.OK)
        } catch (e: JpaObjectRetrievalFailureException) {
            ResponseEntity(HttpStatus.NOT_FOUND)
        } catch (e: Exception) {
            ResponseEntity(HttpStatus.BAD_REQUEST)
        }
    }

    @DeleteMapping("/{contractId}")
    fun deleteContractById(@PathVariable contractId: String): ResponseEntity<String> {
        logger.info("Deleting contract by id $contractId")
        return try {
            contractService.deleteContract(contractId)
            ResponseEntity("Contract deleted by id $contractId", HttpStatus.OK)
        } catch (e: JpaObjectRetrievalFailureException) {
            ResponseEntity(HttpStatus.NOT_FOUND)
        } catch (e: DataIntegrityViolationException) {
            ResponseEntity(HttpStatus.BAD_REQUEST)
        }
    }

}
