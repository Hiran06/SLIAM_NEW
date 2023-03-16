package com.r3.ncr.api.controller

import com.r3.ncr.api.dto.*
import com.r3.ncr.api.extensions.getName
import com.r3.ncr.api.service.CodeLookupService
import org.slf4j.Logger
import org.slf4j.LoggerFactory
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.orm.jpa.JpaObjectRetrievalFailureException
import org.springframework.security.access.prepost.PreAuthorize
import org.springframework.web.bind.annotation.*
import java.lang.IllegalStateException
import java.security.Principal

@RestController
@RequestMapping("/code-lookups")
class CodeLookupController(private var codeLookupService: CodeLookupService) {

    private val logger: Logger = LoggerFactory.getLogger(CodeLookupController::class.java)

    @PostMapping
    //@PreAuthorize("hasAnyAuthority('ncr-client', 'ncr-admin')")
    fun createCodeLookup(principal: Principal?, @RequestBody codeLookupDto: CodeLookupDto): ResponseEntity<Any?> {
        return try {
            val codeLookupId = codeLookupService.createCodeLookup(codeLookupDto.toModel(principal.getName()))
            ResponseEntity(codeLookupService.getCodeLookupById(codeLookupId).toCodeLookupDto(), HttpStatus.OK)
        } catch (e: DataIntegrityViolationException) {
            ResponseEntity(
                ErrorResponse(
                    ErrorCodes.DUPLICATE_RECORD_ERROR, e.message,
                    (" Cause: " + e.cause + " "+e.cause?.cause) ?: e.message
                ), HttpStatus.INTERNAL_SERVER_ERROR
            )
        } catch (e: Exception) {
            ResponseEntity(
                ErrorResponse(
                    ErrorCodes.UNEXPECTED_SERVER_ERROR, e.message,
                    (" Cause: " + e.cause + " "+e.cause?.cause) ?: e.message
                ), HttpStatus.INTERNAL_SERVER_ERROR
            )
        }
    }

    @GetMapping
    //@PreAuthorize("hasAnyAuthority('ncr-client', 'ncr-admin')")
    fun listActiveCodeLookup(): ResponseEntity<Any?> {
        logger.info("getting active codeLookup list")
        return try {
            val codeLookupList = codeLookupService.listActiveCodeLookup()
            ResponseEntity(codeLookupList.map { it.toCodeLookupDto() }.toMutableList(), HttpStatus.OK)
        } catch (e: Exception) {
            ResponseEntity(
                ErrorResponse(
                    ErrorCodes.UNEXPECTED_SERVER_ERROR, e.message,
                    (" Cause: " + e.cause + " "+e.cause?.cause) ?: e.message
                ), HttpStatus.INTERNAL_SERVER_ERROR
            )
        }
    }

    @GetMapping("/findByCategory")
    //@PreAuthorize("hasAnyAuthority('ncr-client', 'ncr-admin')")
    fun findCodeLookupByCategory(@RequestParam category: String): ResponseEntity<Any?> {
        logger.info("getting active codeLookup list belonging to Category")
        return try {
            val codeLookupList = codeLookupService.getCodeLookupByCategory(category)
            ResponseEntity(codeLookupList.map { it.toCodeLookupDto() }.toMutableList(), HttpStatus.OK)
        } catch (e: Exception) {
            ResponseEntity(
                ErrorResponse(
                    ErrorCodes.UNEXPECTED_SERVER_ERROR, e.message,
                    (" Cause: " + e.cause + " "+e.cause?.cause) ?: e.message
                ), HttpStatus.INTERNAL_SERVER_ERROR
            )
        }
    }

    @GetMapping("/{codeLookupId}")
    //@PreAuthorize("hasAnyAuthority('ncr-client', 'ncr-admin')")
    fun getCodeLookupById(@PathVariable codeLookupId: String): ResponseEntity<Any?> {
        logger.info("getting codeLookup by id $codeLookupId")
        return try {
            val codeLookup = codeLookupService.getCodeLookupById(codeLookupId)
            ResponseEntity(codeLookup.toCodeLookupDto(), HttpStatus.OK)
        } catch (e: Exception) {
            ResponseEntity(
                ErrorResponse(
                    ErrorCodes.RECORD_NOT_FOUND_ERROR, e.message,
                    (" Cause: " + e.cause + " "+e.cause?.cause) ?: e.message
                ), HttpStatus.NOT_FOUND
            )
        }
    }

    @PutMapping("/{codeLookupId}")
    //@PreAuthorize("hasAnyAuthority('ncr-client', 'ncr-admin')")
    fun updateCodeLookup(
        principal: Principal?,
        @PathVariable codeLookupId: String,
        @RequestBody codeLookupDto: CodeLookupDto
    ): ResponseEntity<Any?> {
        logger.info("Updating codeLookup by id $codeLookupId")
        return try {
            val codeLookup =
                codeLookupService.updateCodeLookup(codeLookupId, codeLookupDto.toModel(principal.getName()))
            ResponseEntity(codeLookup.toCodeLookupDto(), HttpStatus.OK)
        } catch (ex: Exception) {
            when (ex) {
                is IllegalAccessException, is IllegalStateException, is JpaObjectRetrievalFailureException -> {
                    ResponseEntity(
                        ErrorResponse(ErrorCodes.RECORD_NOT_FOUND_ERROR, ex.message, " Cause: " + ex.cause + " "+ex.cause?.cause),
                        HttpStatus.NOT_FOUND
                    )
                }

                else -> ResponseEntity(
                    ErrorResponse(
                        ErrorCodes.INVALID_REQUEST_ERROR,
                        ex.message,
                        " Cause: " + ex.cause + " "+ex.cause?.cause
                    ), HttpStatus.BAD_REQUEST
                )
            }
        }
    }

    @DeleteMapping("/{codeLookupId}")
    //@PreAuthorize("hasAnyAuthority('ncr-client', 'ncr-admin')")
    fun deleteCodeLookupById(principal: Principal?, @PathVariable codeLookupId: String): ResponseEntity<Any> {
        logger.info("Deleting codeLookup by id $codeLookupId")
        return try {
            codeLookupService.deleteCodeLookup(codeLookupId)
            ResponseEntity("CodeLookup deleted by id $codeLookupId", HttpStatus.OK)
        } catch (ex: Exception) {
            when (ex) {
                is IllegalAccessException, is IllegalStateException, is JpaObjectRetrievalFailureException -> {
                    ResponseEntity(
                        ErrorResponse(ErrorCodes.RECORD_NOT_FOUND_ERROR, ex.message, " Cause: " + ex.cause + " "+ex.cause?.cause),
                        HttpStatus.NOT_FOUND
                    )
                }

                else -> ResponseEntity(
                    ErrorResponse(
                        ErrorCodes.INVALID_REQUEST_ERROR,
                        ex.message,
                        " Cause: " + ex.cause + " "+ex.cause?.cause
                    ), HttpStatus.BAD_REQUEST
                )
            }
        }
    }

}
