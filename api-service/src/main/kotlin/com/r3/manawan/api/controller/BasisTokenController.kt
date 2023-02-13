package com.r3.manawan.api.controller

import com.r3.manawan.api.client.dto.BasisTokenStateDto
import com.r3.manawan.api.client.dto.BurnReasonStateDto
import com.r3.manawan.api.model.BasisToken
import com.r3.manawan.api.model.enum.Status
import com.r3.manawan.api.service.BasisTokenQueryCriteria
import com.r3.manawan.api.service.BasisTokenService
import java.util.UUID
import org.slf4j.Logger
import org.slf4j.LoggerFactory
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/basisTokens")
class BasisTokenController(private var basisTokenService: BasisTokenService) {

    private val logger: Logger = LoggerFactory.getLogger(BasisTokenController::class.java)

    @PostMapping
    fun createBasisToken(@RequestBody basisToken: BasisToken) {
        basisTokenService.createBasisToken(basisToken, UUID.randomUUID().toString())
    }

    @GetMapping
    fun getBasisTokens(
        @RequestParam(required = false) originatorId: String?,
        @RequestParam(required = false) fileId: String?,
        @RequestParam(required = false) status: Status?,
        @RequestParam(required = false) contractNumber: Int?
        ) : List<BasisToken> {
        return basisTokenService.findBasisTokens(
            BasisTokenQueryCriteria(
                originatorId = originatorId,
                status = status,
                fileId = fileId,
                contractNumber = contractNumber)
        )
    }

    @GetMapping("/state")
    fun getBasisTokens(
        @RequestParam ledgerId: String
    ) : BasisTokenStateDto? {
        return basisTokenService.getBasisTokenState(ledgerId)
    }

    @GetMapping("/burnreason")
    fun getBurnReason(
        @RequestParam tokenId: String
    ) : BurnReasonStateDto? {
        return basisTokenService.getBurnReasonState(tokenId)
    }
}