package com.r3.ncr.api.controller

import com.r3.ncr.api.dto.ContractserviceDto
import com.r3.ncr.api.dto.toContractserviceDto
import com.r3.ncr.api.dto.toModel
import com.r3.ncr.api.dto.toSiteDto
import com.r3.ncr.api.service.ContractService
import com.r3.ncr.api.service.ContractserviceService
import org.slf4j.Logger
import org.slf4j.LoggerFactory
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.orm.jpa.JpaObjectRetrievalFailureException
import org.springframework.web.bind.annotation.*

@RestController
@RequestMapping("/v1/services")
class ContractserviceController(private var contractserviceService: ContractserviceService) {

    private val logger: Logger = LoggerFactory.getLogger(ContractserviceController::class.java)

    @PostMapping
    //@PreAuthorize("hasAuthority('ncr')")
    fun createContractservice(@RequestBody contractserviceDto: ContractserviceDto): ResponseEntity<Any?> {
        val contractserviceId = contractserviceService.createContractservice (contractserviceDto.toModel("0"))
        return try {
            ResponseEntity(contractserviceId, HttpStatus.OK)
        } catch (e: DataIntegrityViolationException) {
            ResponseEntity(HttpStatus.BAD_REQUEST)
        }
    }

    @GetMapping
    fun listActiveContractService(): ResponseEntity<List<ContractserviceDto>?> {
        logger.info("getting active contract service list")
        return try {
            val contractServiceList = contractserviceService.listActiveContractservice()
            ResponseEntity(contractServiceList.map { it.toContractserviceDto() }.toMutableList(), HttpStatus.OK)
        } catch (e: Exception) {
            ResponseEntity(HttpStatus.BAD_REQUEST)
        }
    }

    @GetMapping("/findByContractservice?contractservice-id={contractserviceId}")
    fun findByContractservice(contractserviceId: String): ResponseEntity<List<Any>?> {
        logger.info("getting active contractserviceId list belonging to Contract")
        return try {
            val contractList = contractserviceService.getContractserviceByContractId(contractserviceId)
            ResponseEntity(contractList, HttpStatus.OK)
        } catch (e: Exception) {
            ResponseEntity(HttpStatus.BAD_REQUEST)
        }
    }

    @GetMapping("/{contractserviceId}")
    fun getContractserviceById(@PathVariable contractserviceId: String): ResponseEntity<Any?> {
        logger.info("getting contractservice by id $contractserviceId")
        return try {
            val contract = contractserviceService.getContractserviceById(contractserviceId)
            ResponseEntity(contract, HttpStatus.OK)
        } catch (e: JpaObjectRetrievalFailureException) {
            ResponseEntity(HttpStatus.NOT_FOUND)
        }catch (e: Exception) {
            ResponseEntity(HttpStatus.BAD_REQUEST)
        }
    }

    @PutMapping("/{contractserviceId}")
    fun updateContract(@PathVariable contractserviceId: String, @RequestBody contractserviceDto: ContractserviceDto): ResponseEntity<Any?> {
        logger.info("Updating contract by id $contractserviceId")
        return try {
            val contract = contractserviceService.updateContractservice(contractserviceId, contractserviceDto.toModel("0"))
            ResponseEntity(contract, HttpStatus.OK)
        } catch (e: JpaObjectRetrievalFailureException) {
            ResponseEntity(HttpStatus.NOT_FOUND)
        } catch (e: Exception) {
            ResponseEntity(HttpStatus.BAD_REQUEST)
        }
    }

    @DeleteMapping("/{contractserviceId}")
    fun deleteContractserviceById(@PathVariable contractserviceId: String): ResponseEntity<String> {
        logger.info("Deleting contract by id $contractserviceId")
        return try {
            contractserviceService.deleteContractservice(contractserviceId)
            ResponseEntity("Contract Service deleted by id $contractserviceId", HttpStatus.OK)
        } catch (e: JpaObjectRetrievalFailureException) {
            ResponseEntity(HttpStatus.NOT_FOUND)
        } catch (e: DataIntegrityViolationException) {
            ResponseEntity(HttpStatus.BAD_REQUEST)
        }
    }

}
