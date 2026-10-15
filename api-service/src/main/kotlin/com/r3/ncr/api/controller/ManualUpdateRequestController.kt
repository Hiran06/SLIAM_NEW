package com.r3.ncr.api.controller

import com.r3.ncr.api.dto.ErrorCodes
import com.r3.ncr.api.dto.ErrorResponse
import com.r3.ncr.api.dto.ManualUpdateRequestDto
import com.r3.ncr.api.dto.ManualUpdateStatusUpdateDto
import com.r3.ncr.api.exception.ExceptionMessages.Companion.INTERNAL_ERROR
import com.r3.ncr.api.extensions.HEADER_PAGINATION_PAGE_COUNT
import com.r3.ncr.api.extensions.HEADER_PAGINATION_TOTAL_COUNT
import com.r3.ncr.api.extensions.formatMessage
import com.r3.ncr.api.service.ManualUpdateRequestService
import com.r3.ncr.api.service.ManualUpdateRequestValidationException
import com.r3.ncr.api.service.UserInfoService
import jakarta.servlet.http.HttpSession
import org.slf4j.Logger
import org.slf4j.LoggerFactory
import org.springframework.core.io.ByteArrayResource
import org.springframework.http.HttpHeaders
import org.springframework.http.HttpStatus
import org.springframework.http.MediaType
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.*

@RestController
@RequestMapping("/manual-update-requests")
class ManualUpdateRequestController(
    private val manualUpdateRequestService: ManualUpdateRequestService,
    private val userInfoService: UserInfoService
) {

    private val logger: Logger = LoggerFactory.getLogger(ManualUpdateRequestController::class.java)

    @GetMapping("/control-panel")
    fun listManualUpdateRequests(
        @RequestParam(defaultValue = "0") page: Int,
        @RequestParam(defaultValue = "50") size: Int,
        @RequestParam(required = false) sortBy: String?,
        @RequestParam(required = false) sortOrder: String?,
        @RequestParam allParams: Map<String, String>
    ): ResponseEntity<Any?> {
        logger.info("Fetching manual update requests")
        return try {
            val requestPage = manualUpdateRequestService.listManualUpdateRequests(page, size, sortBy, sortOrder, allParams)
            val headers = HttpHeaders()
            headers.add(HEADER_PAGINATION_TOTAL_COUNT, requestPage.totalElements.toString())
            headers.add(HEADER_PAGINATION_PAGE_COUNT, requestPage.totalPages.toString())
            ResponseEntity(requestPage.content, headers, HttpStatus.OK)
        } catch (e: ManualUpdateRequestValidationException) {
            logger.warn(e.message)
            ResponseEntity(ErrorResponse(ErrorCodes.INVALID_REQUEST_ERROR, e.message), HttpStatus.BAD_REQUEST)
        } catch (e: Exception) {
            logger.error(e.formatMessage())
            ResponseEntity(
                ErrorResponse(ErrorCodes.UNEXPECTED_SERVER_ERROR, INTERNAL_ERROR),
                HttpStatus.INTERNAL_SERVER_ERROR
            )
        }
    }

    @GetMapping("/control-panel/export")
    fun exportManualUpdateRequests(
        @RequestParam(required = false) sortBy: String?,
        @RequestParam(required = false) sortOrder: String?,
        @RequestParam allParams: Map<String, String>
    ): ResponseEntity<Any?> {
        logger.info("Exporting manual update requests to csv")
        return try {
            val csv = manualUpdateRequestService.exportManualUpdateRequests(sortBy, sortOrder, allParams)
            ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=ManualUpdateRequests.csv")
                .contentType(MediaType.parseMediaType("application/csv"))
                .body(ByteArrayResource(csv.toByteArray()))
        } catch (e: ManualUpdateRequestValidationException) {
            logger.warn(e.message)
            ResponseEntity(ErrorResponse(ErrorCodes.INVALID_REQUEST_ERROR, e.message), HttpStatus.BAD_REQUEST)
        } catch (e: Exception) {
            logger.error(e.formatMessage())
            ResponseEntity(
                ErrorResponse(ErrorCodes.UNEXPECTED_SERVER_ERROR, INTERNAL_ERROR),
                HttpStatus.INTERNAL_SERVER_ERROR
            )
        }
    }

    @GetMapping("/control-panel/status-counts")
    fun getManualUpdateRequestStatusCounts(): ResponseEntity<Any?> {
        logger.info("Fetching manual update request status counts")
        return try {
            ResponseEntity.ok(manualUpdateRequestService.getManualUpdateRequestStatusCounts())
        } catch (e: Exception) {
            logger.error(e.formatMessage())
            ResponseEntity(
                ErrorResponse(ErrorCodes.UNEXPECTED_SERVER_ERROR, INTERNAL_ERROR),
                HttpStatus.INTERNAL_SERVER_ERROR
            )
        }
    }

    @PatchMapping("/control-panel/status-update")
    fun updateManualUpdateRequestStatus(
        @RequestBody request: ManualUpdateStatusUpdateDto
    ): ResponseEntity<Any?> {
        logger.info("Updating status of manual update request ${request.id}")
        return try {
            request.status ?: throw ManualUpdateRequestValidationException("A status is required.")
            ResponseEntity.ok(manualUpdateRequestService.updateManualUpdateRequestStatus(request))
        } catch (e: ManualUpdateRequestValidationException) {
            logger.error(e.message)
            ResponseEntity(ErrorResponse(ErrorCodes.INVALID_REQUEST_ERROR, e.message), HttpStatus.BAD_REQUEST)
        } catch (e: Exception) {
            logger.error(e.formatMessage())
            ResponseEntity(
                ErrorResponse(ErrorCodes.UNEXPECTED_SERVER_ERROR, INTERNAL_ERROR),
                HttpStatus.INTERNAL_SERVER_ERROR
            )
        }
    }

    @PostMapping
    fun createManualUpdateRequest(@RequestBody request: ManualUpdateRequestDto, httpSession: HttpSession): ResponseEntity<Any?> {
        logger.info("Creating manual update request")
        return try {
            val userInfo = userInfoService.getLoggedInUserDetails(httpSession)
            manualUpdateRequestService.createManualUpdateRequest(request, userInfo.emailId)
            ResponseEntity("Manual Update Request Created Successfully", HttpStatus.CREATED)
        } catch (e: ManualUpdateRequestValidationException) {
            logger.warn(e.message)
            ResponseEntity(
                ErrorResponse(ErrorCodes.INVALID_REQUEST_ERROR, e.message),
                HttpStatus.BAD_REQUEST
            )
        } catch (e: Exception) {
            logger.error(e.formatMessage())
            ResponseEntity(
                ErrorResponse(
                    ErrorCodes.INVALID_REQUEST_ERROR, INTERNAL_ERROR
                ), HttpStatus.BAD_REQUEST
            )
        }
    }
}