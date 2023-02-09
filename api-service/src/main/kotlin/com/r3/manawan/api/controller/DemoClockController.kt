package com.r3.manawan.api.controller

import com.r3.manawan.api.service.ClockService
import com.r3.manawan.api.service.ManawanTokenPerformanceService
import com.r3.manawan.cordapp.flows.FlowResult
import com.r3.manawan.cordapp.flows.manawantoken.UnapproveManawanToken
import java.util.UUID
import net.corda.client.rpc.CordaRPCConnection
import net.corda.core.messaging.FlowHandle
import org.springframework.context.annotation.Profile
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.stereotype.Service
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/clock")
@Profile("corda")
class DemoClockController(
    private var clockService: ClockService,
    private val manawanTokenPerformanceService: ManawanTokenPerformanceService,
    private val demoService: DemoService
) {

    // TODO orchestrate it for all the nodes
    @PostMapping("/{date}")
    fun setClock(@PathVariable date: String): ResponseEntity<Any> {
        return try {
            val clockResult = clockService.setClock(date)
            if (clockResult.contains(null)) {
                ResponseEntity(
                    ErrorResponse(ErrorCodes.UNEXPECTED_SERVER_ERROR, null),
                    HttpStatus.INTERNAL_SERVER_ERROR
                )
            } else {
                ResponseEntity(clockResult, HttpStatus.OK)
            }
        } catch (ex: Exception) {
            ResponseEntity(
                ErrorResponse(ErrorCodes.UNEXPECTED_SERVER_ERROR, ex.message),
                HttpStatus.INTERNAL_SERVER_ERROR
            )
        }
    }

    @GetMapping("/date")
    fun getNodesDates(): ResponseEntity<Any> =
        try {
            ResponseEntity(clockService.getClockDate(), HttpStatus.OK)
        } catch (ex: Exception) {
            ResponseEntity(
                ErrorResponse(ErrorCodes.UNEXPECTED_SERVER_ERROR, ex.message),
                HttpStatus.INTERNAL_SERVER_ERROR
            )
        }


    @PostMapping("/manawan-monthly-performance-report")
    fun executeMonthlyReport() {
        manawanTokenPerformanceService.monthlyReport()
    }

    @GetMapping("/unapprove-manawan-token/{id}")
    fun unapproveManawanToken(@PathVariable id: UUID) {
        demoService.unapproveManawanToken(id)
    }
}

open class DemoService(
    private val manawanRpcConnection: CordaRPCConnection
) {
    fun unapproveManawanToken(id: UUID) {
        val flow: FlowHandle<FlowResult<UUID>> = manawanRpcConnection.proxy.startFlowDynamic(
            UnapproveManawanToken::class.java,
            id
        )
        flow.returnValue.get()
    }
}
