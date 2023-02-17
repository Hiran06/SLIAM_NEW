package com.r3.ncr.api.controller

import com.fasterxml.jackson.annotation.JsonCreator
import com.r3.ncr.api.dto.*
import com.r3.ncr.api.extensions.getName
import com.r3.ncr.api.service.AssetService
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
@RequestMapping("/assets")
class AssetController(private var assetService: AssetService) {

    private val logger: Logger = LoggerFactory.getLogger(AssetController::class.java)

    @CrossOrigin
    @PostMapping
    @JsonCreator
    //@PreAuthorize("hasAuthority('ncr')")
    fun createAsset(principal: Principal?, @RequestBody assetDto: AssetDto): ResponseEntity<Any?> {
        return try {
            val assetId = assetService.createAsset(assetDto.toModel(principal.getName()))
            ResponseEntity(assetService.getAssetById(assetId).toAssetDto(), HttpStatus.OK)
        } catch (e: DataIntegrityViolationException) {
            ResponseEntity(ErrorResponse(ErrorCodes.DUPLICATE_RECORD_ERROR, e.message ," Cause: "+ e.cause ?: e.message), HttpStatus.INTERNAL_SERVER_ERROR)
        } catch (e: Exception) {
            ResponseEntity(ErrorResponse(ErrorCodes.INVALID_REQUEST_ERROR, e.message ," Cause: "+ e.cause ?: e.message), HttpStatus.BAD_REQUEST)
        }
    }
    @CrossOrigin
    @GetMapping
    //@PreAuthorize("hasAuthority('ncr')")
    fun listActiveAsset(): ResponseEntity<Any?> {
        logger.info("getting active asset list")
        return try {
            val assetList = assetService.listActiveAsset()
            ResponseEntity(assetList.map { it.toAssetDto() }.toMutableList(), HttpStatus.OK)
        } catch (e: Exception) {
            ResponseEntity(ErrorResponse(ErrorCodes.UNEXPECTED_SERVER_ERROR, e.message ," Cause: "+ e.cause ?: e.message), HttpStatus.INTERNAL_SERVER_ERROR)
        }
    }
    @CrossOrigin
    @GetMapping("/findByContract")
    //@PreAuthorize("hasAuthority('ncr')")
    fun findAssetByContract(@RequestParam contract: String): ResponseEntity<Any?> {
        logger.info("getting active asset list belonging to Contract")
        return try {
            val assetList = assetService.getAssetByContractId(contract)
            ResponseEntity(assetList.map { it.toAssetDto() }.toMutableList(), HttpStatus.OK)
        } catch (e: Exception) {
            ResponseEntity(ErrorResponse(ErrorCodes.UNEXPECTED_SERVER_ERROR, e.message ," Cause: "+ e.cause ?: e.message), HttpStatus.INTERNAL_SERVER_ERROR)
        }
    }
    @CrossOrigin
    @GetMapping("/{assetId}")
    //@PreAuthorize("hasAuthority('ncr')")
    fun getAssetById(@PathVariable assetId: String): ResponseEntity<Any?> {
        logger.info("getting asset by id $assetId")
        return try {
            val asset = assetService.getAssetById(assetId)
            ResponseEntity(asset.toAssetDto(), HttpStatus.OK)
        } catch (e: Exception) {
            ResponseEntity(ErrorResponse(ErrorCodes.RECORD_NOT_FOUND_ERROR, e.message ," Cause: "+ e.cause ?: e.message), HttpStatus.NOT_FOUND)
        }
    }
    @CrossOrigin
    @PutMapping("/{assetId}")
    //@PreAuthorize("hasAuthority('ncr')")
    fun updateAsset(principal: Principal?, @PathVariable assetId: String, @RequestBody assetDto: AssetDto): ResponseEntity<Any?> {
        logger.info("Updating asset by id $assetId")
        return try {
            val asset = assetService.updateAsset(assetId, assetDto.toModel(principal.getName()))
            ResponseEntity(asset.toAssetDto(), HttpStatus.OK)
        } catch (ex: Exception) {
            when(ex) {
                is IllegalAccessException, is IllegalStateException , is JpaObjectRetrievalFailureException-> {
                    ResponseEntity(ErrorResponse(ErrorCodes.RECORD_NOT_FOUND_ERROR, ex.message ," Cause: "+ ex.cause), HttpStatus.NOT_FOUND)
                }
                else-> ResponseEntity(ErrorResponse(ErrorCodes.INVALID_REQUEST_ERROR, ex.message ," Cause: "+ ex.cause), HttpStatus.BAD_REQUEST)
            }
        }
    }
    @CrossOrigin
    @DeleteMapping("/{assetId}")
    //@PreAuthorize("hasAuthority('ncr')")
    fun deleteAssetById(principal: Principal?, @PathVariable assetId: String): ResponseEntity<Any> {
        logger.info("Deleting asset id: $assetId By $principal")
        return try {
            assetService.deleteAsset(assetId)
            ResponseEntity("Asset deleted by id $assetId", HttpStatus.OK)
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
