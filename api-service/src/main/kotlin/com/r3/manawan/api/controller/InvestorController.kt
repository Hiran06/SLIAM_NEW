package com.r3.manawan.api.controller

import com.r3.manawan.api.dto.InvestorDto
import com.r3.manawan.api.dto.toModel
import com.r3.manawan.api.extensions.getName
import com.r3.manawan.api.model.Approval
import com.r3.manawan.api.model.Investor
import com.r3.manawan.api.model.enum.ApprovalStatus
import com.r3.manawan.api.service.ApprovalService
import com.r3.manawan.api.service.InvestorService
import com.r3.manawan.api.service.KeycloakManagementService
import java.security.Principal
import java.time.LocalDate
import org.slf4j.Logger
import org.slf4j.LoggerFactory
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.security.access.prepost.PreAuthorize
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/investors")
open class InvestorController(
    private val investorService: InvestorService,
    private val approvalService: ApprovalService,
    private val keycloakManagementService: KeycloakManagementService
) {

    val logger: Logger = LoggerFactory.getLogger(InvestorController::class.java)

    @PostMapping
    @PreAuthorize("hasAuthority('manawan-onboarder')")
    open fun createInvestorAccount(
        principal: Principal?,
        @RequestBody investorDto: InvestorDto
    ): ResponseEntity<Any> {
        return try {
            logger.info("Creating investor with name ${investorDto.investorName}")
            val uuid = investorService.createInvestorAccount(investorDto.toModel(principal.getName()))
            ResponseEntity(
                investorService.getInvestorById(uuid.toString()),
                HttpStatus.OK
            )
        } catch (e: DataIntegrityViolationException) {
            ResponseEntity(
                ErrorResponse(ErrorCodes.DUPLICATE_INVESTOR, "Investor ${investorDto.investorName} already exists"),
                HttpStatus.BAD_REQUEST
            )
        } catch (e: Exception) {
            return ResponseEntity(
                ErrorResponse(ErrorCodes.UNEXPECTED_SERVER_ERROR, e.message), HttpStatus.INTERNAL_SERVER_ERROR
            )
        }
    }

    @GetMapping
    @PreAuthorize("hasAuthority('manawan-onboarder') or hasAuthority('manawan-approver') or hasAuthority('manawan-token-manager')")
    open fun listInvestorsByState(
        @RequestParam state: String?,
        @RequestParam approvalStatus: ApprovalStatus?
    ): ResponseEntity<Any> {
        logger.info("Returning investors by state $state")
        return try {
            ResponseEntity(investorService.listInvestorsByState(state, approvalStatus), HttpStatus.OK)
        } catch (e: Exception) {
            return ResponseEntity(
                ErrorResponse(ErrorCodes.UNEXPECTED_SERVER_ERROR, e.message), HttpStatus.INTERNAL_SERVER_ERROR
            )
        }
    }

    @GetMapping("/{investorName}")
    @PreAuthorize("hasAuthority('manawan-onboarder') or hasAuthority('manawan-approver') or hasAuthority('manawan-token-manager')")
    open fun getInvestorByName(@PathVariable investorName: String): ResponseEntity<Any> {
        logger.info("Returning investor by name $investorName")
        return try {
            val investor = investorService.lookupInvestorByName(investorName)
            ResponseEntity(investor, HttpStatus.OK)
        } catch (e: IllegalStateException) {
            return ResponseEntity(
                ErrorResponse(ErrorCodes.INVESTOR_DOES_NOT_EXIST, "Investor $investorName does not exist"),
                HttpStatus.NOT_FOUND
            )
        } catch (e: Exception) {
            return ResponseEntity(
                ErrorResponse(ErrorCodes.UNEXPECTED_SERVER_ERROR, e.message), HttpStatus.INTERNAL_SERVER_ERROR
            )
        }
    }

    @PutMapping("/{investorId}")
    @PreAuthorize("hasAuthority('manawan-onboarder')")
    open fun updateInvestor(
        @PathVariable investorId: String,
        @RequestBody investor: Investor
    ): ResponseEntity<Any> {
        logger.info("Returning investor by id $investorId")
        try {
            investorService.getInvestorById(investorId)
            return ResponseEntity(investorService.updateInvestor(investorId, investor), HttpStatus.OK)
        } catch (e: IllegalStateException) {
            return ResponseEntity(
                ErrorResponse(ErrorCodes.INVESTOR_DOES_NOT_EXIST, "Investor $investorId does not exist"),
                HttpStatus.NOT_FOUND
            )
        } catch (e: Exception) {
            return ResponseEntity(
                ErrorResponse(ErrorCodes.UNEXPECTED_SERVER_ERROR, e.message), HttpStatus.INTERNAL_SERVER_ERROR
            )
        }
    }

    @DeleteMapping("/{investorId}")
    @PreAuthorize("hasAuthority('manawan-onboarder')")
    open fun deleteInvestor(@PathVariable investorId: String): ResponseEntity<Any> {
        logger.info("Deleting investor by id $investorId")
        try {
            investorService.getInvestorById(investorId)
            return ResponseEntity(investorService.deleteInvestor(investorId), HttpStatus.OK)
        } catch (e: IllegalStateException) {
            return ResponseEntity(
                ErrorResponse(ErrorCodes.INVESTOR_DOES_NOT_EXIST, "Investor $investorId does not exist"),
                HttpStatus.NOT_FOUND
            )
        } catch (e: Exception) {
            return ResponseEntity(
                ErrorResponse(ErrorCodes.UNEXPECTED_SERVER_ERROR, e.message), HttpStatus.INTERNAL_SERVER_ERROR
            )
        }
    }

    @GetMapping("/unapproved")
    @PreAuthorize("hasAuthority('manawan-approver')")
    open fun listUnapprovedInvestors(): ResponseEntity<Any> {
        logger.info("Listing unapproved investors")
        try {
            return ResponseEntity(investorService.listUnapprovedInvestors(), HttpStatus.OK)
        } catch (e: Exception) {
            return ResponseEntity(
                ErrorResponse(ErrorCodes.UNEXPECTED_SERVER_ERROR, e.message), HttpStatus.INTERNAL_SERVER_ERROR
            )
        }
    }

    @PostMapping("/{investorId}/approve")
    @PreAuthorize("hasAuthority('manawan-approver')")
    open fun approveInvestor(
        principal: Principal?,
        @PathVariable investorId: String
    ): ResponseEntity<Any> {
        logger.info("Approving investor by id $investorId")
        try {
            val investor = investorService.getInvestorById(investorId)
            if (investor.createdBy == principal.getName())
                throw error("The creator and the approver cannot be the same user")


            keycloakManagementService.createSubGroup(investor.investorName, "manawan-investors")

            val approvalDb = approvalService.saveApproval(
                Approval(
                    id = null,
                    approvedBy = principal.getName(),
                    approvedDate = LocalDate.now()
                )
            )
            investorService.approveInvestor(investorId, approvalDb)
            return ResponseEntity(HttpStatus.OK)
        } catch (e: IllegalStateException) {
            return ResponseEntity(
                ErrorResponse(ErrorCodes.INVESTOR_DOES_NOT_EXIST, "Investor $investorId does not exist"),
                HttpStatus.NOT_FOUND
            )
        } catch (e: Exception) {
            return ResponseEntity(
                ErrorResponse(ErrorCodes.UNEXPECTED_SERVER_ERROR, e.message), HttpStatus.INTERNAL_SERVER_ERROR
            )
        }
    }
}
