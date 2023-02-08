package com.r3.ncr.api.controller

import com.r3.ncr.api.dto.SiteDto
import com.r3.ncr.api.dto.toCustomerDto
import com.r3.ncr.api.dto.toModel
import com.r3.ncr.api.dto.toSiteDto
import com.r3.ncr.api.service.SiteService
import org.slf4j.Logger
import org.slf4j.LoggerFactory
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.orm.jpa.JpaObjectRetrievalFailureException
import org.springframework.web.bind.annotation.*

@RestController
@RequestMapping("/v1/sites")
class SiteController(private var siteService: SiteService) {

    private val logger: Logger = LoggerFactory.getLogger(SiteController::class.java)

    @PostMapping
    //@PreAuthorize("hasAuthority('ncr')")
    fun createSite(@RequestBody siteDto: SiteDto): ResponseEntity<Any?> {
        val siteId = siteService.createSite(siteDto.toModel("0"))
        return try {
            ResponseEntity(siteId, HttpStatus.OK)
        } catch (e: DataIntegrityViolationException) {
            ResponseEntity(HttpStatus.BAD_REQUEST)
        }
    }

    @GetMapping
    fun listActiveSite(): ResponseEntity<List<SiteDto>?> {
        logger.info("getting active site list")
        return try {
            val siteList = siteService.listActiveSite()
            ResponseEntity(siteList.map { it.toSiteDto() }.toMutableList(), HttpStatus.OK)
        } catch (e: Exception) {
            ResponseEntity(HttpStatus.BAD_REQUEST)
        }
    }

    @GetMapping("/findByCustomer?customer-id={customerId}")
    fun findSiteByCustomerId(customerId: String): ResponseEntity<List<SiteDto>?> {
        logger.info("getting active site list belonging to customer")
        return try {
            val siteList = siteService.findSitesByCustomerId(customerId)
            ResponseEntity(siteList.map{it.toSiteDto()}.toMutableList(), HttpStatus.OK)
        } catch (e: Exception) {
            ResponseEntity(HttpStatus.BAD_REQUEST)
        }
    }

    @GetMapping("/{siteId}")
    fun getSiteById(@PathVariable siteId: String): ResponseEntity<Any?> {
        logger.info("getting site by id $siteId")
        return try {
            val site = siteService.getSiteById(siteId)
            ResponseEntity(site.toSiteDto(), HttpStatus.OK)
        } catch (e: JpaObjectRetrievalFailureException) {
            ResponseEntity(HttpStatus.NOT_FOUND)
        } catch (e: Exception) {
            ResponseEntity(HttpStatus.BAD_REQUEST)
        }
    }

    @PutMapping("/{siteId}")
    fun updateSite(@PathVariable siteId: String, @RequestBody siteDto: SiteDto): ResponseEntity<Any?> {
        logger.info("Updating site by id $siteId")
        return try {
            val site = siteService.updateSite(siteId, siteDto.toModel("0"))
            ResponseEntity(site, HttpStatus.OK)
        } catch (e: JpaObjectRetrievalFailureException) {
            ResponseEntity(HttpStatus.NOT_FOUND)
        } catch (e: Exception) {
            ResponseEntity(HttpStatus.BAD_REQUEST)
        }
    }

    @DeleteMapping("/{siteId}")
    fun deleteSiteById(@PathVariable siteId: String): ResponseEntity<String> {
        logger.info("Deleting site by id $siteId")
        return try {
            siteService.deleteSite(siteId)
            ResponseEntity("Site deleted by id $siteId", HttpStatus.OK)
        } catch (e: JpaObjectRetrievalFailureException) {
            ResponseEntity(HttpStatus.NOT_FOUND)
        } catch (e: DataIntegrityViolationException) {
            ResponseEntity(HttpStatus.BAD_REQUEST)
        }
    }

}
