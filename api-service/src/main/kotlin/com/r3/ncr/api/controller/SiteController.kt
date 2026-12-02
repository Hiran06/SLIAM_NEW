package com.r3.ncr.api.controller

import com.r3.ncr.api.dto.*
import com.r3.ncr.api.exception.ExceptionMessages.Companion.INTERNAL_ERROR
import com.r3.ncr.api.exception.ExceptionMessages.Companion.RECORD_NOT_FOUND
import com.r3.ncr.api.extensions.*
import com.r3.ncr.api.service.SiteService
import com.r3.ncr.api.service.UserInfoService
import jakarta.servlet.http.HttpSession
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
import java.security.Principal

@RestController
@RequestMapping("/sites")
class SiteController(private var siteService: SiteService,
                     private val userInfoService: UserInfoService) {

    private val logger: Logger = LoggerFactory.getLogger(SiteController::class.java)

    @PostMapping
    //@PreAuthorize("hasAnyAuthority('ncr-client', 'ncr-admin')")
    fun createSite(principal: Principal, @RequestBody siteDto: SiteDto): ResponseEntity<Any?> {
        return try {
            /*  val customerId = if(isCustomerUser()){
                  userService.getAuthenticCustomerNbr()!!
              }else{
                  siteDto.customer?.id
              }*/
            val customerId = siteDto.customer?.id

            val siteId = siteService.createSite(siteDto.toModel(principal.loginId(), customerId!!))
            ResponseEntity(siteService.getSiteById(siteId).toSiteDto(), HttpStatus.OK)
        } catch (e: DataIntegrityViolationException) {
            logger.error(e.formatMessage())
            ResponseEntity(
                ErrorResponse(
                    ErrorCodes.DUPLICATE_RECORD_ERROR, INTERNAL_ERROR
                ), HttpStatus.INTERNAL_SERVER_ERROR
            )
        }
    }

    @GetMapping
    //@PreAuthorize("hasAnyAuthority('ncr-client', 'ncr-admin')")
    fun listActiveSite(@RequestParam paramMap: MutableMap<String, String>,
                       @RequestParam(defaultValue = "0") page: Int,
                       @RequestParam(defaultValue = "50") size: Int): ResponseEntity<Any?> {
        logger.info("Getting active site list")
        return try {
            val pageable: Pageable = PageRequest.of(page, size)

            /*if(isCustomerUser()){
                paramMap["customerId"] = userService.getAuthenticCustomerNbr()!!
            }*/

            val sitePage = siteService.listActiveSite(paramMap, pageable)

            val headers = HttpHeaders()
            headers.add(HEADER_PAGINATION_TOTAL_COUNT, sitePage.totalElements.toString())
            headers.add(HEADER_PAGINATION_PAGE_COUNT, sitePage.totalPages.toString())
            ResponseEntity(sitePage.content.map { it.toSiteDto() }.toMutableList(), headers, HttpStatus.OK)
        } catch (e: Exception) {
            logger.error(e.formatMessage())
            ResponseEntity(
                ErrorResponse(
                    ErrorCodes.INVALID_REQUEST_ERROR, INTERNAL_ERROR
                ), HttpStatus.BAD_REQUEST
            )
        }
    }

    @GetMapping("/{siteId}")
    //@PreAuthorize("hasAnyAuthority('ncr-client', 'ncr-admin')")
    fun getSiteById(@PathVariable siteId: String): ResponseEntity<Any?> {
        logger.info("getting site by id $siteId")
        return try {
            val site = siteService.getSiteById(siteId)
            ResponseEntity(site.toSiteDto(), HttpStatus.OK)
        } catch (e: Exception) {
            logger.error(e.formatMessage())
            ResponseEntity(
                ErrorResponse(
                    ErrorCodes.RECORD_NOT_FOUND_ERROR, INTERNAL_ERROR
                ), HttpStatus.NOT_FOUND
            )
        }
    }

    @GetMapping("/search")
    fun searchSites(
        @RequestParam(required = false) q: String?,
        @RequestParam(required = false) assetId: String?,
        httpSession: HttpSession
    ): ResponseEntity<Any?> {
        logger.info("Searching sites")
        val term = q.normalised()
        val assetRef = assetId.normalised()
        if (term == null || assetRef == null || term.length !in 2..100) {
            return ResponseEntity(ErrorResponse(ErrorCodes.INVALID_REQUEST_ERROR, "Search requires assetId and q of 2 to 100 characters"),
                HttpStatus.BAD_REQUEST)
        }

        return try {
            val userInfo = userInfoService.getLoggedInUserDetails(httpSession)
            val mcns = userInfo.mcns ?: emptyList()
            val allowedMcns = when {
                userInfo.isAdmin() -> null
                userInfo.isNCRUser() && mcns.isEmpty() -> null
                else -> mcns
            }
            val sites = siteService.searchSites(term, assetRef, allowedMcns)
            ResponseEntity(sites.map { it.toSiteSearchDto() }, HttpStatus.OK)
        } catch (e: NoSuchElementException) {
            ResponseEntity(ErrorResponse(ErrorCodes.RECORD_NOT_FOUND_ERROR, e.message), HttpStatus.NOT_FOUND)
        } catch (e: Exception) {
            logger.error(e.formatMessage())
            ResponseEntity(ErrorResponse(ErrorCodes.INVALID_REQUEST_ERROR, INTERNAL_ERROR), HttpStatus.INTERNAL_SERVER_ERROR)
        }
    }

    private fun String?.normalised(): String? = this?.trim()?.takeIf { it.isNotEmpty() }

    @PutMapping("/{siteId}")
    //@PreAuthorize("hasAnyAuthority('ncr-client', 'ncr-admin')")
    fun updateSite(
        principal: Principal,
        @PathVariable siteId: String,
        @RequestBody siteDto: SiteDto
    ): ResponseEntity<Any?> {
        logger.info("Updating site by id $siteId")
        return try {
            /*val customerId = if(isCustomerUser()){
                userService.getAuthenticCustomerNbr()!!
            }else{
                siteDto.customer?.id
            }*/
            val customerId =  siteDto.customer?.id
            val site = siteService.updateSite(siteId, siteDto.toModel(principal.loginId(), customerId!!))
            ResponseEntity(site.toSiteDto(), HttpStatus.OK)
        } catch (ex: Exception) {
            when (ex) {
                is IllegalAccessException, is IllegalStateException, is JpaObjectRetrievalFailureException -> {
                    logger.error(ex.formatMessage())
                    ResponseEntity(
                        ErrorResponse(ErrorCodes.RECORD_NOT_FOUND_ERROR, RECORD_NOT_FOUND),
                        HttpStatus.NOT_FOUND
                    )
                }

                else -> {
                    logger.error(ex.formatMessage())
                    ResponseEntity(
                        ErrorResponse(ErrorCodes.INVALID_REQUEST_ERROR, INTERNAL_ERROR),
                        HttpStatus.BAD_REQUEST
                    )
                }
            }
        }
    }

}