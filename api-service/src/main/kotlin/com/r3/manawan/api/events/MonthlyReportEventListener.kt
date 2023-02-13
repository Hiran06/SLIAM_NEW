package com.r3.manawan.api.events

import com.r3.manawan.api.client.dto.DefaultPaymentDto
import com.r3.manawan.api.client.dto.InsurancePaymentDto
import com.r3.manawan.api.client.dto.toBasisTokenUpdateDto
import com.r3.manawan.api.model.BasisToken
import com.r3.manawan.api.model.enum.Status
import com.r3.manawan.api.repository.MonthlyUpdateRepository
import com.r3.manawan.api.service.BasisTokenQueryCriteria
import com.r3.manawan.api.service.BasisTokenService
import com.r3.manawan.api.service.FileService
import com.r3.manawan.api.service.ManawanTokenService
import com.r3.manawan.api.service.InvestorPaymentService
import com.r3.manawan.api.service.OriginatorPaymentService
import com.r3.manawan.cordapp.states.BurnReasons
import java.math.BigDecimal
import java.util.UUID
import org.slf4j.Logger
import org.slf4j.LoggerFactory
import org.springframework.context.ApplicationListener
import org.springframework.scheduling.annotation.Async
import org.springframework.stereotype.Component

@Component
class MonthlyReportEventListener(
    private var basisTokenService: BasisTokenService,
    private val manawanTokenService: ManawanTokenService,
    private val weeklyReportRepository: MonthlyUpdateRepository,
    private val investorPaymentService: InvestorPaymentService,
    private val originatorPaymentService: OriginatorPaymentService,
    private val fileService: FileService
) : ApplicationListener<MonthlyReport> {
    val logger: Logger = LoggerFactory.getLogger(MonthlyReportEventListener::class.java)

    @Async
    override fun onApplicationEvent(event: MonthlyReport) {
        val originators: MutableSet<UUID> = mutableSetOf()
        val reports = weeklyReportRepository.getAllWeeklyReportsByFileStorage(event.message)
        var token: BasisToken?
        fileService.updateProgressStatus(event.message, Status.InProgress)
        for (report in reports) {
            token = basisTokenService.findBasisTokens(
                BasisTokenQueryCriteria(originatorId = report.originatorId, contractNumber = report.contractNumber)
            )
                .firstOrNull()
            if (token != null) {
                when {
                    report.default -> {
                        // case 1 of default payment. Payment received post burning of basis tokens
                        if (token.status == Status.Default && report.payableRate != BigDecimal.ZERO) {
                            logger.info("Found default event. Creating Default Payment state")
                            originatorPaymentService.createDefaultPayment(
                                listOf(
                                    DefaultPaymentDto(
                                        originatorAccountId = UUID.fromString(report.originatorId),
                                        basisTokenId = UUID.fromString(token.ledgerId!!),
                                        paymentAmount = report.payableRate
                                    )
                                )
                            )
                        } else if (token.status != Status.Default && report.payableRate != BigDecimal.ZERO) {
                            // case 2 report indicates default and make default payment at same time
                            logger.info("Found default event. Creating Default Payment state")
                            originatorPaymentService.createDefaultPayment(
                                listOf(
                                    DefaultPaymentDto(
                                        originatorAccountId = UUID.fromString(report.originatorId),
                                        basisTokenId = UUID.fromString(token.ledgerId!!),
                                        paymentAmount = report.payableRate
                                    )
                                )
                            )

                            logger.info("Burn Basis tokens")
                            basisTokenService.burnBasisTokens(UUID.fromString(token.ledgerId!!), BurnReasons.Default)

                            logger.info("Burn leasing Payments")
                            basisTokenService.burnOutstandingLeasingPayments(UUID.fromString(token.ledgerId!!))
                        } else if (token.status != Status.Default && report.payableRate == BigDecimal.ZERO) {
                            // case3: report indicates default but payment not receved at the same time
                            logger.info("Burn Basis tokens")
                            basisTokenService.burnBasisTokens(UUID.fromString(token.ledgerId!!), BurnReasons.Default)

                            logger.info("Burn leasing Payments")
                            basisTokenService.burnOutstandingLeasingPayments(UUID.fromString(token.ledgerId!!))
                        }
                    }
                    report.earlyTermination -> {
                        logger.info("Found insurance event. Creating Insurance Payment state")
                        originatorPaymentService.createInsurancePayment(
                            listOf(
                                InsurancePaymentDto(
                                    originatorAccountId = UUID.fromString(report.originatorId),
                                    basisTokenId = UUID.fromString(token.ledgerId!!),
                                    paymentAmount = report.payableRate
                                )
                            )
                        )

                        logger.info("Burn Basis tokens")
                        basisTokenService.burnBasisTokens(UUID.fromString(token.ledgerId!!), BurnReasons.EarlyRepayment).toString()

                        logger.info("Burn leasing Payments")
                        basisTokenService.burnOutstandingLeasingPayments(UUID.fromString(token.ledgerId!!))
                    }
                    else                      -> {
                        logger.info("Calling monthly basis token update flow for ${report.id} contractId ${report.contractNumber}")
                        basisTokenService.monthlyBasisTokenUpdate(report.toBasisTokenUpdateDto(UUID.fromString(token.ledgerId)))
                        logger.info("Token with id ${token.id} successfully updated!")
                        originators.add(UUID.fromString(token.originatorId))
                    }
                }


            } else {
                logger.info("Token not found for report ${report.id} with originatorId ${report.originatorId} and contract number ${report.contractNumber}")
            }
        }

        fileService.updateProgressStatus(event.message, Status.Completed)

        logger.info("burning manawan tokens")
        // Burn Manawan Tokens
        manawanTokenService.burnManawanTokens()

        logger.info("creating leasing payments in the api")
        // Create Aggregated Leasing Payments Per Originator and ManawanToken
        originators.forEach { originatorPaymentService.createLeasingPayments(it) }

        logger.info("calculating notional value for manawan tokens")
        manawanTokenService.calculateNotionalValue()

        logger.info("creating coupon payments for manawan tokens")
        manawanTokenService.createCouponPayments()

        logger.info("Creating running fee payments for all eligable manawan tokens")
        try {
            investorPaymentService.createRunningFeePayments()
        } catch (e:Exception) {
            logger.info("Running fee creation failed with message ${e.message}")
        }
    }
}
