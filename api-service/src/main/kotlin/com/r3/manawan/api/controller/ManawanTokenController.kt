package com.r3.manawan.api.controller

import com.r3.manawan.api.client.dto.ManawanTokenDto
import com.r3.manawan.api.client.dto.ManawanTokenMonthlyReportDto
import com.r3.manawan.api.client.dto.TokenApproval
import com.r3.manawan.api.client.dto.TokenRatingDto
import com.r3.manawan.api.client.dto.addCreatedBy
import com.r3.manawan.api.extensions.getName
import com.r3.manawan.api.extensions.getOrganisation
import com.r3.manawan.api.model.Investor
import com.r3.manawan.api.repository.projections.IndustryConcentrationPj
import com.r3.manawan.api.service.ManawanTokenPerformanceService
import com.r3.manawan.api.service.ManawanTokenService
import com.r3.manawan.api.service.InvestorService
import com.r3.manawan.cordapp.states.ApprovalStatus
import java.security.Principal
import java.time.LocalDate
import org.slf4j.Logger
import org.slf4j.LoggerFactory
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.security.access.prepost.PreAuthorize
import org.springframework.security.core.Authentication
import org.springframework.security.core.context.SecurityContextHolder
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/manawanTokens")
open class ManawanTokenController(
    private var manawanTokenService: ManawanTokenService,
    private var investorService: InvestorService,
    private val manawanTokenPerformanceService: ManawanTokenPerformanceService
) {
    val logger: Logger = LoggerFactory.getLogger(ManawanTokenController::class.java)

    @PostMapping
    @PreAuthorize("hasAuthority('manawan-token-manager')")
    open fun createManawanToken(
        principal: Principal?,
        @RequestBody manawanTokenDto: ManawanTokenDto
    ): ResponseEntity<Any?> {
        logger.info("Creating ManawanToken")
        try {
            val investor: Investor = investorService.lookupInvestorByName(manawanTokenDto.investorName)
            return ResponseEntity(
                manawanTokenService.proposeToken(investor, manawanTokenDto.addCreatedBy(principal.getName())),
                HttpStatus.OK
            )
        } catch (e: NoSuchElementException) {
            e.printStackTrace()
            return ResponseEntity(
                ErrorResponse(ErrorCodes.INVESTOR_DOES_NOT_EXIST, e.message),
                HttpStatus.BAD_REQUEST
            )
        } catch (e: Exception) {
            e.printStackTrace()
            return ResponseEntity(
                ErrorResponse(ErrorCodes.UNEXPECTED_SERVER_ERROR, e.message),
                HttpStatus.INTERNAL_SERVER_ERROR
            )
        }
    }

    @GetMapping
    @PreAuthorize("hasAnyAuthority('manawan-admin', 'manawan-token-manager', 'manawan-approver', 'aifm-approver', 'manawan-investor', 'manawan-asset-originator')")
    open fun getManawanTokens(
        @RequestParam approvalStatus: ApprovalStatus?,
        principal: Principal?
    ): ResponseEntity<Any> {
        try {
            val auth: Authentication = SecurityContextHolder.getContext().authentication
            val roles = auth.authorities.map { a -> a.toString() }
            val tokens = approvalStatus?.let {
                manawanTokenService.getTokens(roles, getOrganisation(principal))
                    .filter { it?.approvalStatus.toString() == approvalStatus.toString() }
            }
                ?: manawanTokenService.getTokens(roles, getOrganisation(principal))
            return ResponseEntity(tokens, HttpStatus.OK)
        } catch (e: Exception) {
            e.printStackTrace()
            return ResponseEntity(
                ErrorResponse(ErrorCodes.UNEXPECTED_SERVER_ERROR, e.message),
                HttpStatus.INTERNAL_SERVER_ERROR
            )
        }
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyAuthority('manawan-admin', 'manawan-token-manager', 'manawan-approver', 'aifm-approver', 'manawan-investor', 'manawan-asset-originator')")
    open fun getManawanToken(@PathVariable id: String, principal: Principal?): ResponseEntity<Any> {
        try {
            val auth: Authentication = SecurityContextHolder.getContext().authentication
            val roles = auth.authorities.map { a -> a.toString() }
            val token = manawanTokenService.getToken(id, roles, getOrganisation(principal))
                ?: return ResponseEntity(
                    ErrorResponse(ErrorCodes.manawan_TOKEN_NOT_FOUND, "The specified ManawanToken $id does not exist"),
                    HttpStatus.NOT_FOUND)
            return ResponseEntity(token, HttpStatus.OK)
        } catch (e: Exception) {
            e.printStackTrace()
            return ResponseEntity(
                ErrorResponse(ErrorCodes.UNEXPECTED_SERVER_ERROR, e.message),
                HttpStatus.INTERNAL_SERVER_ERROR
            )
        }
    }

    @PutMapping("/{id}/approve")
    @PreAuthorize("hasAuthority('manawan-approver')")
    open fun approveManawanToken(principal: Principal?, @PathVariable id: String): ResponseEntity<Any> {
        try {
            val token = manawanTokenService.getToken(id)
                ?: return ResponseEntity(
                    ErrorResponse(ErrorCodes.manawan_TOKEN_NOT_FOUND, "The specified ManawanToken $id does not exist"),
                    HttpStatus.NOT_FOUND)
            if (token.approvalStatus == TokenApproval.APPROVED)
                return ResponseEntity(
                    ErrorResponse(ErrorCodes.manawan_TOKEN_ALREADY_APPROVED, "The specified ManawanToken is already approved"),
                    HttpStatus.BAD_REQUEST)
            if (token.createdBy == principal.getName())
                return ResponseEntity(
                    ErrorResponse(ErrorCodes.APPROVER_CANNOT_BE_RESOURCE_CREATOR, "The creator and the approver cannot be the same user"),
                    HttpStatus.BAD_REQUEST)
            val investorStatus = investorService.lookupInvestorByName(token.investorName).approvalStatus
            println(investorStatus)
            manawanTokenService.approveToken(id, principal.getName(), investorStatus.convertToCordaEnum())
            return ResponseEntity(HttpStatus.OK)
        } catch (e: Exception) {
            e.printStackTrace()
            return ResponseEntity(
                ErrorResponse(ErrorCodes.UNEXPECTED_SERVER_ERROR, e.message),
                HttpStatus.INTERNAL_SERVER_ERROR
            )
        }
    }

    @PutMapping("/{id}/edit-rating")
    @PreAuthorize("hasAuthority('manawan-token-manager')")
    open fun editTokenRating(@PathVariable id: String, @RequestBody rating: TokenRatingDto): ResponseEntity<Any> {
        try {
            val token = manawanTokenService.getToken(id)
                ?: return ResponseEntity(
                    ErrorResponse(
                        ErrorCodes.manawan_TOKEN_NOT_FOUND,
                        "The specified ManawanToken $id does not exist"
                    ),
                    HttpStatus.NOT_FOUND
                )
            if (rating.creditRating == token.rating.creditRating && rating.esgRating == token.rating.esgRating) {
                return ResponseEntity(
                    ErrorResponse(ErrorCodes.manawan_TOKEN_RATING_IS_THE_SAME, "The token rating is the same"),
                    HttpStatus.BAD_REQUEST
                )
            }
            manawanTokenService.editTokenRating(id, rating)
            return ResponseEntity(HttpStatus.OK)
        } catch (e: Exception) {
            e.printStackTrace()
            return ResponseEntity(
                ErrorResponse(ErrorCodes.UNEXPECTED_SERVER_ERROR, e.message),
                HttpStatus.INTERNAL_SERVER_ERROR
            )
        }
    }

    @GetMapping("/{id}/residual-value")
    open fun  getManawanTokenResidualValue(@PathVariable id: String): ResponseEntity<Double?> {
        return ResponseEntity(manawanTokenService.calculateResidualValue(id), HttpStatus.OK)
    }

    @GetMapping("/{id}/live-performance-report")
    //@PreAuthorize("hasAnyAuthority('manawan-admin', 'manawan-token-manager', 'manawan-approver', 'aifm-approver')")
    open fun  getManawanLivePerformanceReport(@PathVariable id: String): ResponseEntity<ManawanTokenMonthlyReportDto> =
        ResponseEntity(manawanTokenPerformanceService.getLiveReport(id), HttpStatus.OK)

    @GetMapping("/performance-reports")
    @PreAuthorize("hasAnyAuthority('manawan-admin', 'manawan-token-manager', 'manawan-approver', 'aifm-approver')")
    open fun  getManawanPerformanceReports(): ResponseEntity<List<ManawanTokenMonthlyReportDto>> =
        ResponseEntity(manawanTokenPerformanceService.getAllReports(), HttpStatus.OK)

    @GetMapping("/performance-reports/investors/{investorName}")
    @PreAuthorize("hasAnyAuthority('manawan-admin', 'manawan-token-manager', 'manawan-approver', 'aifm-approver', 'manawan-investor')")
    open fun  getManawanPerformanceReports(@PathVariable investorName: String): ResponseEntity<List<ManawanTokenMonthlyReportDto>> =
        ResponseEntity(manawanTokenPerformanceService.getAllReportsByInvestor(investorName), HttpStatus.OK)

    @GetMapping("/performance-reports/{id}")
    @PreAuthorize("hasAnyAuthority('manawan-admin', 'manawan-token-manager', 'manawan-approver', 'aifm-approver', 'manawan-investor', 'manawan-asset-originator')")
    open fun getTokenPerformanceReports(@PathVariable id: String): ResponseEntity<List<ManawanTokenMonthlyReportDto>> =
        ResponseEntity(manawanTokenPerformanceService.getTokenPerformanceReports(id), HttpStatus.OK)

    @GetMapping("/performance-reports/{id}/{date}/basis-tokens/count")
    @PreAuthorize("hasAnyAuthority('manawan-admin', 'manawan-token-manager', 'manawan-approver', 'aifm-approver', 'manawan-investor')")
    open fun getPerformanceReportBasisTokenCount(@PathVariable id: String, @PathVariable date: String): ResponseEntity<Int> =
        ResponseEntity(manawanTokenPerformanceService.getBasisTokensCountByReport(id, LocalDate.parse(date)), HttpStatus.OK)

    @GetMapping("/performance-reports/{id}/{date}")
    @PreAuthorize("hasAnyAuthority('manawan-admin', 'manawan-token-manager', 'manawan-approver', 'aifm-approver', 'manawan-investor')")
    open fun getPerformanceReport(@PathVariable id: String, @PathVariable date: String): ResponseEntity<ManawanTokenMonthlyReportDto> =
        ResponseEntity(manawanTokenPerformanceService.getTokenPerformanceReport(id, LocalDate.parse(date)), HttpStatus.OK)

    @GetMapping("industry-concentration/{id}")
    open fun getIndustryConcentration(@PathVariable id: String): ResponseEntity<List<IndustryConcentrationPj>?> =
        ResponseEntity(manawanTokenPerformanceService.getIndustryConcentration(id), HttpStatus.OK)
}
