package com.r3.manawan.api.controller

import com.r3.manawan.api.dto.ConfirmPaymentDto
import com.r3.manawan.api.dto.CreateInvestmentPaymentsDto
import com.r3.manawan.api.dto.toCreatePaymentDtos
import com.r3.manawan.api.service.ManawanPaymentService
import com.r3.manawan.cordapp.states.PaymentConfirmation
import com.r3.manawan.cordapp.states.PaymentState
import com.r3.manawan.cordapp.states.PaymentStatus
import java.security.Principal
import java.util.UUID
import org.keycloak.KeycloakPrincipal
import org.keycloak.adapters.springsecurity.token.KeycloakAuthenticationToken
import org.slf4j.Logger
import org.slf4j.LoggerFactory
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.security.access.prepost.PreAuthorize
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/payments")
open class PaymentController(private val manawanPaymentService: ManawanPaymentService) {

    val logger: Logger = LoggerFactory.getLogger(PaymentController::class.java)

    @PostMapping
    @PreAuthorize("hasAnyAuthority('manawan-admin', 'manawan-token-manager')")
    open fun createsSchedulePayments(
        principal: Principal?,
        @RequestBody investmentPaymentsDto: CreateInvestmentPaymentsDto
    ): ResponseEntity<Any> {
        return try {
            ResponseEntity(manawanPaymentService.createsSchedulePayments(investmentPaymentsDto.toCreatePaymentDtos())!!, HttpStatus.OK)
        } catch (e: DataIntegrityViolationException) {
            ResponseEntity(ErrorResponse(ErrorCodes.DUPLICATE_PAYMENT, e.message), HttpStatus.BAD_REQUEST)
        }
    }

    @GetMapping
    @PreAuthorize("hasAnyAuthority('manawan-admin', 'manawan-token-manager', 'aifm-approver', 'manawan-investor', 'manawan-asset-originator')")
    open fun listPayments(
        @RequestParam tokenId: UUID?,
        @RequestParam fromAccountId: UUID?,
        @RequestParam toAccountId: UUID?,
        @RequestParam state: PaymentState?,
        @RequestParam type: List<PaymentStatus>?
    ): ResponseEntity<Any> {
        return try {
            ResponseEntity(manawanPaymentService.listPayments(tokenId, fromAccountId, toAccountId, state, type)!!, HttpStatus.OK)
        } catch (e: Exception) {
            ResponseEntity(ErrorResponse(ErrorCodes.UNEXPECTED_SERVER_ERROR, e.message), HttpStatus.INTERNAL_SERVER_ERROR)
        }
    }

    @PostMapping("/{paymentId}/confirm")
    @PreAuthorize("hasAnyAuthority('manawan-admin', 'aifm-approver')")
    open fun approvePayment(
        principal: Principal?,
        @PathVariable paymentId: String,
        @RequestBody confirmation: ConfirmPaymentDto
    ): ResponseEntity<Any> {
        val loginName: String = ((principal as KeycloakAuthenticationToken).principal as KeycloakPrincipal<*>)
            .keycloakSecurityContext.token.preferredUsername
        logger.info("User ${loginName} has supplied approval $confirmation.")
        return try {
            val id = UUID.fromString(paymentId)
            ResponseEntity(manawanPaymentService.confirmPayment(
                PaymentConfirmation(
                    id = id,
                    paidDate = confirmation.paidDate,
                    paidAmount = confirmation.paidAmount,
                    confirmedByUsername = loginName,
                    paymentLateDays = confirmation.paymentLateDays
                )
            )!!, HttpStatus.OK)
        } catch (e: Exception) {
            e.printStackTrace()
            ResponseEntity(ErrorResponse(ErrorCodes.UNEXPECTED_SERVER_ERROR, e.message), HttpStatus.INTERNAL_SERVER_ERROR)
        }
    }

    @GetMapping("/{tokenId}")
    @PreAuthorize("hasAuthority('aifm-approver')")
    open fun listTokenPayments(
        @PathVariable tokenId: UUID
    ): ResponseEntity<Any> {
        return try {
            ResponseEntity(manawanPaymentService.listTokenPayments(tokenId), HttpStatus.OK)
        } catch (e: Exception) {
            ResponseEntity(ErrorResponse(ErrorCodes.UNEXPECTED_SERVER_ERROR, e.message), HttpStatus.INTERNAL_SERVER_ERROR)
        }
    }
}
