package com.r3.ncr.api.controller

import com.r3.ncr.api.dto.ErrorCodes
import com.r3.ncr.api.dto.ErrorResponse
import com.r3.ncr.api.dto.toDto
import com.r3.ncr.api.exception.ExceptionMessages.Companion.CMAP_AUDIT_LOG_FETCH_FAILED
import com.r3.ncr.api.exception.ExceptionMessages.Companion.TRY_AGAIN
import com.r3.ncr.api.extensions.HEADER_PAGINATION_PAGE_COUNT
import com.r3.ncr.api.extensions.HEADER_PAGINATION_TOTAL_COUNT
import com.r3.ncr.api.extensions.formatMessage
import com.r3.ncr.api.service.AuditLogService
import org.slf4j.Logger
import org.slf4j.LoggerFactory
import org.springframework.data.domain.PageRequest
import org.springframework.data.domain.Pageable
import org.springframework.http.HttpHeaders
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/audit-log")
class AuditLogController(
    private val auditLogService: AuditLogService
) {
    private val logger: Logger = LoggerFactory.getLogger(AuditLogController::class.java)

    @GetMapping("/customer-map")
    fun listCustomerMapAuditLog(
        @RequestParam paramMap: Map<String, String>,
        @RequestParam(defaultValue = "0") page: Int,
        @RequestParam(defaultValue = "50") size: Int
    ): ResponseEntity<Any?> {
        logger.info("Getting Cmap Audit Log")
        return try {
            val pageable: Pageable = PageRequest.of(page, size)
            val auditLogPage = auditLogService.listCustomerMapAuditLog(paramMap, pageable)

            val headers = HttpHeaders()
            headers.add(HEADER_PAGINATION_TOTAL_COUNT, auditLogPage.totalElements.toString())
            headers.add(HEADER_PAGINATION_PAGE_COUNT, auditLogPage.totalPages.toString())
            ResponseEntity(auditLogPage.content.map { it.toDto() }, headers, HttpStatus.OK)
        } catch (e: Exception) {
            logger.error(e.formatMessage())
            ResponseEntity(
                ErrorResponse(
                    ErrorCodes.INVALID_REQUEST_ERROR, "$CMAP_AUDIT_LOG_FETCH_FAILED $TRY_AGAIN"
                ), HttpStatus.BAD_REQUEST
            )
        }
    }
}