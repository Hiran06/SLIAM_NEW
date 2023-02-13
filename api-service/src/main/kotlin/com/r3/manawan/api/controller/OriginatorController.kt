package com.r3.manawan.api.controller

import com.r3.manawan.api.dto.OriginatorDto
import com.r3.manawan.api.dto.toModel
import com.r3.manawan.api.extensions.getName
import com.r3.manawan.api.model.Approval
import com.r3.manawan.api.model.Originator
import com.r3.manawan.api.model.enum.ApprovalStatus
import com.r3.manawan.api.service.ApprovalService
import com.r3.manawan.api.service.KeycloakManagementService
import com.r3.manawan.api.service.OriginatorService
import java.security.Principal
import java.time.LocalDate
import java.util.UUID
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
@RequestMapping("/originators")
open class OriginatorController(
    private val originatorService: OriginatorService,
    private val approvalService: ApprovalService,
    private val keycloakManagementService: KeycloakManagementService
) {

    @PostMapping
    @PreAuthorize("hasAuthority('manawan-onboarder')")
    open fun createOriginatorAccount(
        principal: Principal?,
        @RequestBody originatorDto: OriginatorDto
    ): ResponseEntity<UUID> {
        return try {
            ResponseEntity(
                originatorService.createOriginatorAccount(originatorDto.toModel(principal.getName())),
                HttpStatus.OK
            )
        } catch (e: DataIntegrityViolationException) {
            ResponseEntity(HttpStatus.BAD_REQUEST)
        }
    }

    @GetMapping
    @PreAuthorize("hasAnyAuthority('manawan-onboarder', 'manawan-approver', 'manawan-token-manager')")
    open fun getOriginatorsByState(
        @RequestParam state: String?,
        @RequestParam approvalStatus: ApprovalStatus?
    ): ResponseEntity<List<Originator>> =
        ResponseEntity(originatorService.listOriginatorsByState(state, approvalStatus), HttpStatus.OK)

    @GetMapping("/{originatorName}")
    @PreAuthorize("hasAuthority('manawan-onboarder') or hasAuthority('manawan-approver')")
    open fun getOriginatorByName(@PathVariable originatorName: String): ResponseEntity<Originator> =
        try {
            val originator = originatorService.getOriginatorByName(originatorName)
            ResponseEntity(originator, HttpStatus.OK)
        } catch (e: IllegalStateException) {
            ResponseEntity(HttpStatus.NOT_FOUND)
        }

    @PutMapping("/{originatorId}")
    @PreAuthorize("hasAuthority('manawan-onboarder')")
    open fun updateOriginator(
        @PathVariable originatorId: String,
        @RequestBody originator: Originator
    ): ResponseEntity<Originator> =
        try {
            originatorService.getOriginatorById(originatorId)
            ResponseEntity(originatorService.updateOriginator(originatorId, originator), HttpStatus.OK)
        } catch (e: IllegalStateException) {
            ResponseEntity(HttpStatus.NOT_FOUND)
        }

    @DeleteMapping("/{originatorId}")
    @PreAuthorize("hasAuthority('manawan-onboarder')")
    open fun deleteOriginator(@PathVariable originatorId: String): ResponseEntity<Unit> =
        try {
            originatorService.getOriginatorById(originatorId)
            ResponseEntity(originatorService.deleteOriginator(originatorId), HttpStatus.OK)
        } catch (e: IllegalStateException) {
            ResponseEntity(HttpStatus.NOT_FOUND)
        }

    @GetMapping("/unapproved")
    @PreAuthorize("hasAuthority('manawan-approver')")
    open fun listUnapprovedIOriginators(): ResponseEntity<List<Originator>> =
        ResponseEntity(originatorService.listUnapprovedOriginators(), HttpStatus.OK)

    @PostMapping("/{originatorId}/approve")
    @PreAuthorize("hasAuthority('manawan-approver')")
    open fun approveOriginator(
        principal: Principal?,
        @PathVariable originatorId: String
    ): ResponseEntity<String?> =
        try {
            val originator = originatorService.getOriginatorById(originatorId)
            if (originator.createdBy == principal.getName())
                throw error("The creator and the approver cannot be the same user")

            keycloakManagementService.createSubGroup(originatorId, "manawan-asset-originators")

            val approvalDb = approvalService.saveApproval(
                Approval(
                    id = null,
                    approvedBy = principal.getName(),
                    approvedDate = LocalDate.now()
                )
            )
            originatorService.approveOriginator(originatorId, approvalDb)
            ResponseEntity(HttpStatus.OK)
        } catch (e: IllegalStateException) {
            e.printStackTrace()
            ResponseEntity(e.message, HttpStatus.NOT_FOUND)
        }
}
