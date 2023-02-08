package com.r3.ncr.api.controller

import com.r3.ncr.api.dto.AssetDto
import com.r3.ncr.api.dto.toAssetDto
import com.r3.ncr.api.dto.toCustomerDto
import com.r3.ncr.api.dto.toModel
import com.r3.ncr.api.service.AssetService
import org.slf4j.Logger
import org.slf4j.LoggerFactory
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.orm.jpa.JpaObjectRetrievalFailureException
import org.springframework.web.bind.annotation.*
import javax.persistence.EntityNotFoundException

@RestController
@RequestMapping("/v1/assets")
class AssetController(private var assetService: AssetService) {

    private val logger: Logger = LoggerFactory.getLogger(AssetController::class.java)

    @PostMapping
    //@PreAuthorize("hasAuthority('ncr')")
    fun createAsset(@RequestBody assetDto: AssetDto): ResponseEntity<Any?> {
        val assetId = assetService.createAsset(assetDto.toModel("0"))
        return try {
            ResponseEntity(assetId, HttpStatus.OK)
        } catch (e: DataIntegrityViolationException) {
            ResponseEntity(HttpStatus.BAD_REQUEST)
        }
    }

    @GetMapping
    fun listActiveAsset(): ResponseEntity<List<AssetDto>?> {
        logger.info("getting active asset list")
        return try {
            val assetList = assetService.listActiveAsset()
            ResponseEntity(assetList.map { it.toAssetDto() }.toMutableList(), HttpStatus.OK)
        } catch (e: Exception) {
            ResponseEntity(HttpStatus.BAD_REQUEST)
        }
    }

    @GetMapping("/findByContract?contract-id={contractId}")
    fun findAssetByContractId(contractId: String): ResponseEntity<List<Any>?> {
        logger.info("getting active asset list belonging to Contract")
        return try {
            val assetList = assetService.getAssetByContractId(contractId)
            ResponseEntity(assetList.map { it.toAssetDto() }.toMutableList(), HttpStatus.OK)
        } catch (e: Exception) {
            ResponseEntity(HttpStatus.BAD_REQUEST)
        }
    }

    @GetMapping("/{assetId}")
    fun getAssetById(@PathVariable assetId: String): ResponseEntity<Any?> {
        logger.info("getting asset by id $assetId")
        return try {
            val asset = assetService.getAssetById(assetId)
            ResponseEntity(asset, HttpStatus.OK)
        } catch (e: JpaObjectRetrievalFailureException) {
            ResponseEntity(HttpStatus.NOT_FOUND)
        } catch (e: Exception) {
            ResponseEntity(HttpStatus.BAD_REQUEST)
        }
    }

    @PutMapping("/{assetId}")
    fun updateAsset(@PathVariable assetId: String, @RequestBody assetDto: AssetDto): ResponseEntity<Any?> {
        logger.info("Updating asset by id $assetId")
        return try {
            val asset = assetService.updateAsset(assetId, assetDto.toModel("0"))
            ResponseEntity(asset, HttpStatus.OK)
        } catch (e: JpaObjectRetrievalFailureException) {
            ResponseEntity(HttpStatus.NOT_FOUND)
        } catch (e: Exception) {
            ResponseEntity(HttpStatus.BAD_REQUEST)
        }
    }

    @DeleteMapping("/{assetId}")
    fun deleteAssetById(@PathVariable assetId: String): ResponseEntity<String> {
        logger.info("Deleting asset by id $assetId")
        return try {
            assetService.deleteAsset(assetId)
            ResponseEntity("Asset deleted by id $assetId", HttpStatus.OK)
        } catch (e: JpaObjectRetrievalFailureException) {
            ResponseEntity(HttpStatus.NOT_FOUND)
        }catch (e: DataIntegrityViolationException) {
            ResponseEntity(HttpStatus.BAD_REQUEST)
        }
    }

}
