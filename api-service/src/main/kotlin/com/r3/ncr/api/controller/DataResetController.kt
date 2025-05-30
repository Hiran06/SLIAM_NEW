package com.r3.ncr.api.controller

import com.r3.ncr.api.dto.*
import com.r3.ncr.api.extensions.formatMessage
import com.r3.ncr.api.service.support.DataResetService
import org.slf4j.Logger
import org.slf4j.LoggerFactory
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.*
import java.util.*


@RestController
@RequestMapping("/data")
class DataResetController(
    private val dataResetService: DataResetService

) {

    private val logger: Logger = LoggerFactory.getLogger(DataResetController::class.java)
    @DeleteMapping("/reset")
    fun dataReset(): ResponseEntity<Any?> {
        logger.info("Data Reset begin ...")
        return try {
            dataResetService.dataReset()
            ResponseEntity("Data Reset successfully", HttpStatus.OK)
        } catch (e: Exception) {
            logger.error(e.formatMessage())
            ResponseEntity(ErrorResponse(ErrorCodes.UNEXPECTED_SERVER_ERROR, "Data Reset Failed"),
                HttpStatus.INTERNAL_SERVER_ERROR)
        }
    }


}