package com.r3.manawan.api.service

import com.r3.corda.lib.accounts.workflows.flows.AccountInfoByName
import com.r3.manawan.api.client.dto.ManawanTokenMonthlyReportDto
import com.r3.manawan.api.client.dto.convertToDto
import com.r3.manawan.api.model.ManawanTokenCompanyConcentration
import com.r3.manawan.api.model.ManawanTokenIndustryConcentration
import com.r3.manawan.api.model.ManawanTokenMonthlyReport
import com.r3.manawan.api.model.ManawanTokenMonthlyReportKey
import com.r3.manawan.api.repository.ManawanTokenCompanyConcentrationRepository
import com.r3.manawan.api.repository.ManawanTokenIndustryConcentrationRepository
import com.r3.manawan.api.repository.ManawanTokenMonthlyReportRepository
import com.r3.manawan.api.repository.projections.IndustryConcentrationPj
import com.r3.manawan.cordapp.flows.manawantoken.CalculateResidualValueManawanTokenFlow
import com.r3.manawan.cordapp.flows.manawantoken.UpdateManawanTokenAnalytics
import com.r3.manawan.cordapp.flows.manawantoken.performancereport.CalculateCashFlow
import com.r3.manawan.cordapp.flows.payment.IssueSchedulePayments
import com.r3.manawan.cordapp.schema.ManawanSchemaV1
import com.r3.manawan.cordapp.states.ApprovalStatus.APPROVED
import com.r3.manawan.cordapp.states.BasisToken
import com.r3.manawan.cordapp.states.BurnReason
import com.r3.manawan.cordapp.states.BurnReasons
import com.r3.manawan.cordapp.states.ManawanToken
import com.r3.manawan.cordapp.states.Payment
import com.r3.manawan.cordapp.states.PaymentData
import com.r3.manawan.cordapp.states.PaymentState
import com.r3.manawan.cordapp.states.PaymentStateStatus
import com.r3.manawan.cordapp.states.PaymentStatus
import com.r3.manawan.cordapp.util.Parties
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.TemporalAdjusters.firstDayOfMonth
import java.time.temporal.TemporalAdjusters.lastDayOfMonth
import java.util.UUID
import net.corda.client.rpc.CordaRPCConnection
import net.corda.core.messaging.vaultQueryBy
import net.corda.core.node.services.Vault
import net.corda.core.node.services.vault.Builder.`in`
import net.corda.core.node.services.vault.Builder.sum
import net.corda.core.node.services.vault.ColumnPredicate
import net.corda.core.node.services.vault.QueryCriteria
import net.corda.core.node.services.vault.QueryCriteria.VaultCustomQueryCriteria
import net.corda.core.node.services.vault.builder
import net.corda.core.utilities.getOrThrow
import org.slf4j.Logger
import org.slf4j.LoggerFactory
import org.springframework.scheduling.annotation.Scheduled

interface ManawanTokenPerformanceService {

    /**
     * Scheduled task on a monthly basis to store a performance report for each [ManawanToken]
     */
    fun monthlyReport()

    fun getAllReports(): List<ManawanTokenMonthlyReportDto>

    fun getAllReportsByInvestor(investorName: String): List<ManawanTokenMonthlyReportDto>

    fun getBasisTokensCountByReport(id: String, date: LocalDate): Int

    fun getTokenPerformanceReports(id: String): List<ManawanTokenMonthlyReportDto>

    fun getTokenPerformanceReport(id: String, date: LocalDate): ManawanTokenMonthlyReportDto

    fun getIndustryConcentration(id: String): List<IndustryConcentrationPj>?

    fun getLiveReport(id: String): ManawanTokenMonthlyReportDto
}

class ManawanTokenPerformanceServiceImpl(
    private val manawanConn: CordaRPCConnection,
    private val manawanTokenMonthlyReportRepository: ManawanTokenMonthlyReportRepository,
    private val manawanTokenIndustryConcentrationRepository: ManawanTokenIndustryConcentrationRepository,
    private val manawanTokenCompanyConcentrationRepository: ManawanTokenCompanyConcentrationRepository
) : ManawanTokenPerformanceService {

    companion object {
        // this is only for test purpose to simulate the work of the server for months in the future.
        // TODO: IT MUST BE REMOVED WHEN GOING IN PRODUCTION!
        var counter = 0L
    }

    val logger: Logger = LoggerFactory.getLogger(ManawanTokenPerformanceServiceImpl::class.java)

    /**
     * This is scheduled for the first day of each month.
     * // TODO: to revise when it should be executed. Maybe for the end of the month is better.
     */
    @Scheduled(cron = "0 0 0 1 * *")
    override fun monthlyReport() {
        logger.info("monthlyReport has started")
        manawanConn.proxy.startFlowDynamic(UpdateManawanTokenAnalytics::class.java).returnValue.getOrThrow()
        logger.info("getting all approved manawan tokens")
        val tokens = getAllApprovedManawanTokens()
        val localDateNow = LocalDate.now().plusMonths(counter)
        logger.info("--------local date now: $localDateNow")

        tokens.forEach { manawanToken ->
            val id = manawanToken.id
            val basisCriteria = builder {
                VaultCustomQueryCriteria(ManawanSchemaV1.PersistentBasisToken::manawanToken.equal(id))
            }
            val basisTokens = manawanConn.proxy.vaultQueryBy<BasisToken>(basisCriteria).states.map { it.state.data }
            val basisTokensIds = basisTokens.map { it.id }
            val numberBasisTokens = basisTokens.filter {
                it.createdDate.month == localDateNow.month && it.createdDate.year == localDateNow.year
            }.size
            logger.info("basisTokensIds: $basisTokensIds")

            val startDayOfMonth = localDateNow.with(firstDayOfMonth()).atStartOfDay(ZoneId.of("UTC")).toInstant()
            val endDayOfMonth = localDateNow.with(lastDayOfMonth()).plusDays(1).atStartOfDay(ZoneId.of("UTC")).toInstant()
            val recordedBetweenExpression = QueryCriteria.TimeCondition(
                QueryCriteria.TimeInstantType.RECORDED,
                ColumnPredicate.Between(startDayOfMonth, endDayOfMonth)
            )
            val timeCriteria = QueryCriteria.VaultQueryCriteria(timeCondition = recordedBetweenExpression)

            val sumLeasingPayments = if (basisTokensIds.isEmpty()) 0.0
            else sumLeasingPayments(basisTokensIds, timeCriteria)
            val couponAmount = getCouponPaymentAmount(manawanTokenId = id, timeCriteria = timeCriteria)
            val cashFlow =
                manawanConn.proxy.startFlowDynamic(CalculateCashFlow::class.java, id).returnValue.getOrThrow().result!!

            val amortisationPaymentsAmount = getMonthlyPaymentAmount(
                manawanTokenId = id,
                state = PaymentState.CONFIRMED,
                type = PaymentStatus.AMORTISATION_PAYMENT,
                date = localDateNow
            )
            val (earlyPaymentsAmount, defaultPaymentsAmount) =
                if (basisTokensIds.isEmpty()) {
                    Pair(0.0, 0.0)
                } else {
                    Pair(
                        getPaymentsAmount(
                            tokenIds = basisTokensIds,
                            type = PaymentStatus.EARLY_REPAYMENT,
                            timeCriteria = timeCriteria
                        ), getPaymentsAmount(
                            tokenIds = basisTokensIds,
                            type = PaymentStatus.DEFAULT_PAYMENT,
                            timeCriteria = timeCriteria
                        )
                    )
                }

            val residualValue =
                manawanConn.proxy.startFlowDynamic(
                    CalculateResidualValueManawanTokenFlow::class.java,
                    id
                ).returnValue.getOrThrow().result

            val outstandingClaimsValue =
                if (basisTokensIds.isEmpty()) {
                    0.0
                } else {
                    getPaymentsAmount(
                        tokenIds = basisTokensIds,
                        type = PaymentStatus.LEASING_PAYMENT,
                        state = PaymentState.SCHEDULED
                    )
                }
            val initialSetupFee = getPaymentsAmount(
                tokenIds = listOf(id),
                type = PaymentStatus.PLATFORM_FEE_UPFRONT,
                timeCriteria = timeCriteria
            )

            val latePaymentsBasisTokens = basisTokens.count { it.paymentStateStatus == PaymentStateStatus.RED }

            val defaultBurnCriteria = builder {
                VaultCustomQueryCriteria(ManawanSchemaV1.PersistentBurnReason::burnReason.equal(BurnReasons.Default))
            }

            val defaultBasisTokensBurned =
                manawanConn.proxy.vaultQueryBy<BurnReason>(timeCriteria.and(defaultBurnCriteria)).states.size

            val earlyBurnCriteria = builder {
                VaultCustomQueryCriteria(ManawanSchemaV1.PersistentBurnReason::burnReason.equal(BurnReasons.EarlyRepayment))
            }

            val earlyBasisTokensBurned =
                manawanConn.proxy.vaultQueryBy<BurnReason>(timeCriteria.and(earlyBurnCriteria)).states.size

            val runningFee = getMonthlyPaymentAmount(
                manawanTokenId = id,
                state = PaymentState.DIRECTLY_CONFIRMED,
                type = PaymentStatus.PLATFORM_MONTHLY_RUNNING_FEE,
                date = localDateNow
            )

            val lastAmortisationTime =
                manawanToken.startDate.plusMonths(manawanToken.maxLeasingPeriod.toLong() + manawanToken.rampUpPeriod)
            val residualValuePayment =
                if (localDateNow.month == lastAmortisationTime.month && localDateNow.year == lastAmortisationTime.year) {
                    val residualValueEndOfLife = calculateResidualValueEndOfLife(id)

                    if (residualValueEndOfLife > 0.0) {
                        issuePayment(manawanToken, residualValueEndOfLife, localDateNow)
                    }
                    residualValueEndOfLife.toInt()
                } else {
                    0
                }

            val manawanTokenMonthlyReport = ManawanTokenMonthlyReport(
                manawanTokenMonthlyReportKey = ManawanTokenMonthlyReportKey(id.toString(), localDateNow),
                investorName = manawanToken.investorName,
                weightedCrefoScore = manawanToken.weightedCrefoScore,
                numberBasisTokens = numberBasisTokens,
                totalBasisTokens = basisTokens.size,
                notionalValue = manawanToken.notionalValue,
                leasingSum = sumLeasingPayments,
                couponAmount = couponAmount,
                cashFlow = cashFlow,
                amortisationPaymentsAmount = amortisationPaymentsAmount,
                earlyPaymentsAmount = earlyPaymentsAmount,
                defaultPaymentsAmount = defaultPaymentsAmount,
                cashValue = manawanToken.cashValue,
                residualValue = residualValue ?: 0.0,
                outstandingClaimsValue = outstandingClaimsValue,
                initialSetupFee = initialSetupFee,
                runningFee = runningFee,
                latePaymentsBTs = latePaymentsBasisTokens,
                defaultBTsBurned = defaultBasisTokensBurned,
                earlyBTsBurned = earlyBasisTokensBurned,
                residualValuePayment = residualValuePayment
            )

            val gtIndustry =
                manawanTokenIndustryConcentrationRepository.findIndustryConcentrationByManawanToken(id.toString())
                    ?.map {
                        ManawanTokenIndustryConcentration(
                            id = null,
                            rank = it.rank,
                            industryCode = it.customerIndustryCode,
                            totalCount = it.totalCount,
                            industryPercentage = (it.totalCount.toDouble() / (basisTokens.size.toDouble() * 0.01)),
                            monthlyReport = manawanTokenMonthlyReport
                        )
                    } ?: listOf()

            manawanTokenMonthlyReportRepository.save(manawanTokenMonthlyReport)
            logger.info("manawanTokenMonthlyReport has been saved: $manawanTokenMonthlyReport")
            manawanTokenIndustryConcentrationRepository.saveAll(gtIndustry)
            logger.info("IndustryConcentrations have been saved: $gtIndustry")

            val gtCompany =
                manawanTokenCompanyConcentrationRepository.findCompanyConcentrationByManawanToken(id.toString())
                    ?.map {
                        ManawanTokenCompanyConcentration(
                            id = null,
                            rank = it.rank,
                            company = it.company,
                            totalCount = it.totalCount,
                            companyPercentage = (it.totalCount.toDouble() / (basisTokens.size.toDouble() * 0.01)),
                            monthlyReport = manawanTokenMonthlyReport
                        )
                    } ?: listOf()

            manawanTokenCompanyConcentrationRepository.saveAll(gtCompany)
            logger.info("CompanyConcentrations have been saved: $gtCompany")
        }
        logger.info("monthlyReport finished  $counter")
        counter++
    }



    private fun getMonthlyPaymentAmount(
        manawanTokenId: UUID,
        state: PaymentState,
        type: PaymentStatus,
        date: LocalDate
    ): Double {
        val criteria = builder {
            val tokenIdExpression = ManawanSchemaV1.PersistentPayment::tokenId.equal(manawanTokenId)
            val stateExpression = ManawanSchemaV1.PersistentPayment::state.equal(state)
            val typeExpression = ManawanSchemaV1.PersistentPayment::type.equal(type)
            val dateExpression = ManawanSchemaV1.PersistentPayment::scheduledDate.between(
                from = date.with(firstDayOfMonth()),
                to = date.with(lastDayOfMonth()).plusDays(1)
            )
            val sum = ManawanSchemaV1.PersistentPayment::paidAmount.sum()

            VaultCustomQueryCriteria(tokenIdExpression).and(VaultCustomQueryCriteria(stateExpression))
                .and(VaultCustomQueryCriteria(typeExpression)).and(VaultCustomQueryCriteria(dateExpression))
                .and(VaultCustomQueryCriteria(sum))
        }

        return manawanConn.proxy.vaultQueryBy<Payment>(criteria).otherResults.singleOrNull()?.toString()?.toDouble() ?: 0.0
    }

    private fun issuePayment(
        manawanToken: ManawanToken,
        residualValueEndOfLife: Double,
        localDateNow: LocalDate
    ) {
        val payments = listOf(
            PaymentData(
                id = UUID.randomUUID(),
                state = PaymentState.SCHEDULED,
                type = PaymentStatus.AMORTISATION_PAYMENT,
                tokenId = manawanToken.id,
                fromAccount = manawanConn.proxy.startFlowDynamic(
                    AccountInfoByName::class.java,
                    Parties.manawan.partyName
                ).returnValue.getOrThrow().single().state.data.identifier.id,
                toAccount = manawanConn.proxy.startFlowDynamic(
                    AccountInfoByName::class.java,
                    manawanToken.investorName
                ).returnValue.getOrThrow().single().state.data.identifier.id,
                scheduledAmount = residualValueEndOfLife,
                scheduledDate = localDateNow
            )
        )
        manawanConn.proxy.startFlowDynamic(
            IssueSchedulePayments::class.java,
            payments
        ).returnValue.getOrThrow()
    }

    private fun calculateResidualValueEndOfLife(id: UUID): Double {
        val defaultReasonsManawanTokenCriteria = builder {
            VaultCustomQueryCriteria(ManawanSchemaV1.PersistentBurnReason::burnReason.equal(BurnReasons.EndOfLife))
                .and(
                    VaultCustomQueryCriteria(
                        ManawanSchemaV1.PersistentBurnReason::linkedManawanTokenId.equal(id)
                    )
                )
        }
        val burnedBasisTokenIds =
            manawanConn.proxy.vaultQueryBy<BurnReason>(defaultReasonsManawanTokenCriteria)
                .states.map {
                    it.state.data.basisTokenId
                }

        val residualCriteria =
            VaultCustomQueryCriteria(
                ManawanSchemaV1.PersistentBasisToken::uuid.`in`(burnedBasisTokenIds),
                status = Vault.StateStatus.CONSUMED
            )
                .and(
                    VaultCustomQueryCriteria(
                        ManawanSchemaV1.PersistentBasisToken::purchasePrice.sum(),
                        status = Vault.StateStatus.CONSUMED
                    )
                )

        return if (burnedBasisTokenIds.isEmpty()) 0.0
        else (manawanConn.proxy.vaultQueryBy<BasisToken>(residualCriteria).otherResults.firstOrNull()
            ?.toString()?.toDouble()?.times(0.1)) ?: 0.0
    }

    override fun getIndustryConcentration(id: String): List<IndustryConcentrationPj>? {
        return manawanTokenIndustryConcentrationRepository.findIndustryConcentrationByManawanToken(id)
    }

    override fun getLiveReport(id: String): ManawanTokenMonthlyReportDto {
        return buildMonthlyReport(UUID.fromString(id)).convertToDto()
    }

    private fun buildMonthlyReport(id: UUID): ManawanTokenMonthlyReport {
        val localDateNow = LocalDate.now().plusMonths(counter)

        val manawanToken: ManawanToken = getManawanToken(id)

        val basisCriteria = builder {
            VaultCustomQueryCriteria(ManawanSchemaV1.PersistentBasisToken::manawanToken.equal(id))
        }
        val basisTokens = manawanConn.proxy.vaultQueryBy<BasisToken>(basisCriteria).states.map { it.state.data }
        val basisTokensIds = basisTokens.map { it.id }
        val numberBasisTokens = basisTokens.size

        val startDay = manawanToken.startDate.atStartOfDay(ZoneId.of("UTC")).toInstant()
        val endDay =
            manawanToken.startDate.plusMonths(manawanToken.maxLeasingPeriod.toLong()).atStartOfDay(ZoneId.of("UTC"))
                .toInstant()
        val recordedBetweenExpression = QueryCriteria.TimeCondition(
            QueryCriteria.TimeInstantType.RECORDED,
            ColumnPredicate.Between(startDay, endDay)
        )
        val timeCriteria = QueryCriteria.VaultQueryCriteria(timeCondition = recordedBetweenExpression)

        val sumLeasingPayments = if (basisTokensIds.isEmpty()) 0.0
        else getPaymentsAmount(
            tokenIds = listOf(id),
            type = PaymentStatus.LEASING_PAYMENT,
            timeCriteria = timeCriteria
        )

        val couponAmount = getCouponPaymentAmount(manawanTokenId = id, timeCriteria = timeCriteria)
        val cashFlow =
            manawanConn.proxy.startFlowDynamic(CalculateCashFlow::class.java, id).returnValue.getOrThrow().result!!

        val amortisationPaymentsAmount = getPaymentsAmount(
            tokenIds = listOf(id),
            type = PaymentStatus.AMORTISATION_PAYMENT,
            timeCriteria = timeCriteria
        )
        val (earlyPaymentsAmount, defaultPaymentsAmount) =
            if (basisTokensIds.isEmpty()) {
                Pair(0.0, 0.0)
            } else {
                Pair(
                    getPaymentsAmount(
                        tokenIds = basisTokensIds,
                        type = PaymentStatus.EARLY_REPAYMENT,
                        timeCriteria = timeCriteria
                    ), getPaymentsAmount(
                        tokenIds = basisTokensIds,
                        type = PaymentStatus.DEFAULT_PAYMENT,
                        timeCriteria = timeCriteria
                    )
                )
            }

        val residualValue =
            manawanConn.proxy.startFlowDynamic(
                CalculateResidualValueManawanTokenFlow::class.java,
                id
            ).returnValue.getOrThrow().result

        val outstandingClaimsValue =
            if (basisTokensIds.isEmpty()) {
                0.0
            } else {
                getPaymentsAmount(
                    tokenIds = basisTokensIds,
                    type = PaymentStatus.LEASING_PAYMENT,
                    state = PaymentState.SCHEDULED
                )
            }
        val initialSetupFee = getPaymentsAmount(
            tokenIds = listOf(id),
            type = PaymentStatus.PLATFORM_FEE_UPFRONT,
            timeCriteria = timeCriteria
        )

        val latePaymentsBasisTokens = basisTokens.count { it.paymentStateStatus == PaymentStateStatus.RED }

        val defaultBurnCriteria = builder {
            VaultCustomQueryCriteria(ManawanSchemaV1.PersistentBurnReason::burnReason.equal(BurnReasons.Default))
        }

        val defaultBasisTokensBurned =
            manawanConn.proxy.vaultQueryBy<BurnReason>(timeCriteria.and(defaultBurnCriteria)).states.size

        val earlyBurnCriteria = builder {
            VaultCustomQueryCriteria(ManawanSchemaV1.PersistentBurnReason::burnReason.equal(BurnReasons.EarlyRepayment))
        }

        val earlyBasisTokensBurned =
            manawanConn.proxy.vaultQueryBy<BurnReason>(timeCriteria.and(earlyBurnCriteria)).states.size

        val runningFee = getPaymentsAmount(
            tokenIds = listOf(id),
            type = PaymentStatus.PLATFORM_MONTHLY_RUNNING_FEE,
            state = PaymentState.DIRECTLY_CONFIRMED,
            timeCriteria = timeCriteria
        )

        val lastAmortisationTime =
            manawanToken.startDate.plusMonths(manawanToken.maxLeasingPeriod.toLong() + manawanToken.rampUpPeriod)
        val residualValuePayment =
            if (localDateNow.month == lastAmortisationTime.month && localDateNow.year == lastAmortisationTime.year) {
                val residualValueEndOfLife = calculateResidualValueEndOfLife(id)

                if (residualValueEndOfLife > 0.0) {
                    issuePayment(manawanToken, residualValueEndOfLife, localDateNow)
                }
                residualValueEndOfLife.toInt()
            } else {
                0
            }

        return ManawanTokenMonthlyReport(
            manawanTokenMonthlyReportKey = ManawanTokenMonthlyReportKey(id.toString(), localDateNow),
            investorName = manawanToken.investorName,
            weightedCrefoScore = manawanToken.weightedCrefoScore,
            numberBasisTokens = numberBasisTokens,
            totalBasisTokens = basisTokens.size,
            notionalValue = manawanToken.notionalValue,
            leasingSum = sumLeasingPayments,
            couponAmount = couponAmount,
            cashFlow = cashFlow,
            amortisationPaymentsAmount = amortisationPaymentsAmount,
            earlyPaymentsAmount = earlyPaymentsAmount,
            defaultPaymentsAmount = defaultPaymentsAmount,
            cashValue = manawanToken.cashValue,
            residualValue = residualValue ?: 0.0,
            outstandingClaimsValue = outstandingClaimsValue,
            initialSetupFee = initialSetupFee,
            runningFee = runningFee,
            latePaymentsBTs = latePaymentsBasisTokens,
            defaultBTsBurned = defaultBasisTokensBurned,
            earlyBTsBurned = earlyBasisTokensBurned,
            residualValuePayment = residualValuePayment
        )
    }

    private fun getManawanToken(id: UUID): ManawanToken {
        val manawanCriteria = builder {
            VaultCustomQueryCriteria(ManawanSchemaV1.PersistentManawanToken::uuid.equal(id))
        }
        return manawanConn.proxy.vaultQueryBy<ManawanToken>(manawanCriteria).states.first().state.data
    }

    private fun getAllApprovedManawanTokens(): List<ManawanToken> {
        val manawanCriteria = builder {
            VaultCustomQueryCriteria(ManawanSchemaV1.PersistentManawanToken::approvalStatus.equal(APPROVED))
        }
        return manawanConn.proxy.vaultQueryBy<ManawanToken>(manawanCriteria).states.map { it.state.data }
    }

    private fun getCouponPaymentAmount(manawanTokenId: UUID, timeCriteria: QueryCriteria): Double? {
        val couponCriteria = builder {
            val couponManawanExpression = ManawanSchemaV1.PersistentPayment::tokenId.equal(manawanTokenId)
            val paymentTypeExpression = ManawanSchemaV1.PersistentPayment::type.equal(PaymentStatus.COUPON_PAYMENT)
            val confirmedPaymentsExpression = ManawanSchemaV1.PersistentPayment::state.equal(PaymentState.CONFIRMED)

            timeCriteria.and(VaultCustomQueryCriteria(couponManawanExpression))
                .and(VaultCustomQueryCriteria(paymentTypeExpression))
                .and(VaultCustomQueryCriteria(confirmedPaymentsExpression))
        }

        return manawanConn.proxy.vaultQueryBy<Payment>(couponCriteria).states.singleOrNull()?.state?.data?.paidAmount
    }

    private fun getPaymentsAmount(
        tokenIds: List<UUID>,
        type: PaymentStatus,
        state: PaymentState = PaymentState.CONFIRMED,
        timeCriteria: QueryCriteria? = null
    ): Double {
        val criteria = builder {
            val tokenIdExpression = ManawanSchemaV1.PersistentPayment::tokenId.`in`(tokenIds)
            val stateExpression = ManawanSchemaV1.PersistentPayment::state.equal(state)
            val typeExpression = ManawanSchemaV1.PersistentPayment::type.equal(type)
            val sum = ManawanSchemaV1.PersistentPayment::scheduledAmount.sum()

            VaultCustomQueryCriteria(tokenIdExpression).and(VaultCustomQueryCriteria(stateExpression))
                .and(VaultCustomQueryCriteria(typeExpression)).and(VaultCustomQueryCriteria(sum))
        }

        val result = manawanConn.proxy.vaultQueryBy<Payment>(timeCriteria?.and(criteria) ?: criteria)
        if (result.otherResults == listOf(null))
            return 0.0
        return if (result.otherResults.isEmpty()) 0.0 else (result.otherResults.first().toString()
            .toDouble())
    }

    private fun sumLeasingPayments(basisTokensIds: List<UUID>, timeCriteria: QueryCriteria): Double {
        val leasingCriteria = builder {
            val paymentManawanExpression = ManawanSchemaV1.PersistentPayment::tokenId.`in`(basisTokensIds)
            val paymentTypeExpression = ManawanSchemaV1.PersistentPayment::type.equal(PaymentStatus.LEASING_PAYMENT)
            val confirmedPaymentsExpression = ManawanSchemaV1.PersistentPayment::state.equal(PaymentState.CONFIRMED)

            timeCriteria.and(VaultCustomQueryCriteria(paymentManawanExpression))
                .and(VaultCustomQueryCriteria(paymentTypeExpression))
                .and(VaultCustomQueryCriteria(confirmedPaymentsExpression))
        }

        return manawanConn.proxy.vaultQueryBy<Payment>(leasingCriteria).states.map { it.state.data.paidAmount }.sum()
    }

    override fun getAllReports(): List<ManawanTokenMonthlyReportDto> =
        manawanTokenMonthlyReportRepository.getAllReports().map { it.convertToDto() }

    override fun getAllReportsByInvestor(investorName: String): List<ManawanTokenMonthlyReportDto> =
        manawanTokenMonthlyReportRepository.getAllReportsByInvestor(investorName).map { it.convertToDto() }

    override fun getBasisTokensCountByReport(id: String, date: LocalDate): Int =
        manawanTokenMonthlyReportRepository.getBasisTokensCountByReport(id, date)

    override fun getTokenPerformanceReports(id: String): List<ManawanTokenMonthlyReportDto> =
        manawanTokenMonthlyReportRepository.getTokenReports(id).map { it.convertToDto() }

    override fun getTokenPerformanceReport(id: String, date: LocalDate): ManawanTokenMonthlyReportDto =
        manawanTokenMonthlyReportRepository.getTokenPerformanceReport(id, date).convertToDto()
}

class StubManawanTokenPerformanceService : ManawanTokenPerformanceService {
    override fun monthlyReport() {}

    override fun getAllReports(): List<ManawanTokenMonthlyReportDto> = emptyList()

    override fun getAllReportsByInvestor(investorName: String): List<ManawanTokenMonthlyReportDto> =
        emptyList()

    override fun getBasisTokensCountByReport(id: String, date: LocalDate): Int = 0
    override fun getTokenPerformanceReports(id: String): List<ManawanTokenMonthlyReportDto> = emptyList()
    override fun getTokenPerformanceReport(id: String, date: LocalDate): ManawanTokenMonthlyReportDto {
        TODO("Not yet implemented")
    }

    override fun getIndustryConcentration(id: String): List<IndustryConcentrationPj>? {
        TODO("Not yet implemented")
    }

    override fun getLiveReport(id: String): ManawanTokenMonthlyReportDto {
        TODO("Not yet implemented")
    }
}
