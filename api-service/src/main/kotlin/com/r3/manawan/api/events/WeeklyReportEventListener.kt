package com.r3.manawan.api.events

import com.r3.manawan.api.model.BasisToken
import com.r3.manawan.api.service.BasisTokenQueryCriteria
import com.r3.manawan.api.service.BasisTokenService
import com.r3.manawan.api.service.ManawanPaymentService
import java.util.UUID
import org.slf4j.Logger
import org.slf4j.LoggerFactory
import org.springframework.context.ApplicationListener
import org.springframework.scheduling.annotation.Async
import org.springframework.stereotype.Component

@Component
class WeeklyReportEventListener(
    private var basisTokenService: BasisTokenService,
    private val manawanPaymentService: ManawanPaymentService
) : ApplicationListener<FileApproved> {

    val logger: Logger = LoggerFactory.getLogger(WeeklyReportEventListener::class.java)


    @Async
    override fun onApplicationEvent(event: FileApproved) {
        val originators: MutableSet<UUID> = mutableSetOf()
        val tokens: List<BasisToken> = basisTokenService.findBasisTokens(BasisTokenQueryCriteria(fileId = event.message))
        tokens.forEach {
            logger.info("On token with tokenId = ${it.id} and originatorId = ${it.originatorId}")
            basisTokenService.createBasisToken(it, tokenId = it.id!!)
            println("Created token with id ${it.id}")
            originators.add(UUID.fromString(it.originatorId))
        }

        // Create Pending Payments
        originators.forEach { manawanPaymentService.createPendingPayments(it) }
    }
}