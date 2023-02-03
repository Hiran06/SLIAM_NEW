package com.r3.manawan.cordapp.services.manawantoken

import com.r3.manawan.cordapp.schema.ManawanSchemaV1
import com.r3.manawan.cordapp.states.BasisToken
import com.r3.manawan.cordapp.states.Payment
import com.r3.manawan.cordapp.states.PaymentState
import com.r3.manawan.cordapp.states.PaymentStatus
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.TemporalAdjusters
import java.util.UUID
import net.corda.core.node.AppServiceHub
import net.corda.core.node.services.CordaService
import net.corda.core.node.services.queryBy
import net.corda.core.node.services.vault.ColumnPredicate
import net.corda.core.node.services.vault.QueryCriteria
import net.corda.core.node.services.vault.QueryCriteria.VaultCustomQueryCriteria
import net.corda.core.node.services.vault.builder
import net.corda.core.serialization.SingletonSerializeAsToken

@CordaService
class ManawanTokenCalculationService(private val serviceHub: AppServiceHub) : SingletonSerializeAsToken() {

    fun calculateResidualValue(manawanTokenId: UUID): BigDecimal {
        val inputCriteria = builder {
            val basisGreenExpression = ManawanSchemaV1.PersistentBasisToken::manawanToken.equal(manawanTokenId)
            // sum of assetPurchasePrice
            val sum = ManawanSchemaV1.PersistentBasisToken::purchasePrice.sum()
            VaultCustomQueryCriteria(basisGreenExpression).and(VaultCustomQueryCriteria(sum))
        }

        val result = serviceHub.vaultService.queryBy<BasisToken>(inputCriteria).otherResults.firstOrNull()
            ?: return BigDecimal.ZERO
        return (result.toString().toDouble() * 0.1).toBigDecimal().setScale(2, RoundingMode.HALF_UP)

    }

    fun calculateCashFlow(manawanTokenId: UUID): Double {
        val date = serviceHub.clock.instant().atZone(ZoneId.of("UTC")).toLocalDate()
        val startDayOfMonth = date.with(TemporalAdjusters.firstDayOfMonth()).atStartOfDay(ZoneId.of("UTC")).toInstant()
        val endDayOfMonth = date.with(TemporalAdjusters.lastDayOfMonth()).atStartOfDay(ZoneId.of("UTC")).toInstant()
        val recordedBetweenExpression = QueryCriteria.TimeCondition(
            QueryCriteria.TimeInstantType.RECORDED,
            ColumnPredicate.Between(startDayOfMonth, endDayOfMonth)
        )
        val timeCriteria = QueryCriteria.VaultQueryCriteria(timeCondition = recordedBetweenExpression)

        val couponPaymentsAmount =
            getPaymentsPaidAmount(
                manawanTokenId = manawanTokenId,
                type = PaymentStatus.COUPON_PAYMENT,
                date = date,
                timeCriteria = timeCriteria
            )
        val earlyPaymentsAmount =
            getPaymentsPaidAmount(
                manawanTokenId = manawanTokenId,
                type = PaymentStatus.EARLY_REPAYMENT,
                date = date,
                timeCriteria = timeCriteria
            )
        val defaultPaymentsAmount =
            getPaymentsPaidAmount(
                manawanTokenId = manawanTokenId,
                type = PaymentStatus.DEFAULT_PAYMENT,
                date = date,
                timeCriteria = timeCriteria
            )
        val amortisationPaymentsAmount =
            getPaymentsPaidAmount(
                manawanTokenId = manawanTokenId,
                type = PaymentStatus.AMORTISATION_PAYMENT,
                date = date,
                timeCriteria = timeCriteria
            )
        val setupPaymentsAmount =
            getPaymentsPaidAmount(
                manawanTokenId = manawanTokenId,
                type = PaymentStatus.PLATFORM_FEE_UPFRONT,
                date = date,
                timeCriteria = timeCriteria
            )
        val invesmentPaymentsAmount =
            getPaymentsPaidAmount(
                manawanTokenId = manawanTokenId,
                type = PaymentStatus.INVESTMENT_PAYMENT,
                date = date,
                timeCriteria = timeCriteria
            )

        return (
            couponPaymentsAmount + earlyPaymentsAmount + defaultPaymentsAmount + amortisationPaymentsAmount
                - (invesmentPaymentsAmount + setupPaymentsAmount)
            ).toDouble()
    }

    fun calculateCashValue(manawanTokenId: UUID, previousValue: BigDecimal): BigDecimal {
        val date = serviceHub.clock.instant().atZone(ZoneId.of("UTC")).toLocalDate()
        val startDayOfMonth = date.with(TemporalAdjusters.firstDayOfMonth()).atStartOfDay(ZoneId.of("UTC")).toInstant()
        val endDayOfMonth = date.with(TemporalAdjusters.lastDayOfMonth()).atStartOfDay(ZoneId.of("UTC")).toInstant()
        val recordedBetweenExpression = QueryCriteria.TimeCondition(
            QueryCriteria.TimeInstantType.RECORDED,
            ColumnPredicate.Between(startDayOfMonth, endDayOfMonth)
        )
        val timeCriteria = QueryCriteria.VaultQueryCriteria(timeCondition = recordedBetweenExpression)

        val dateLeasing = serviceHub.clock.instant().atZone(ZoneId.of("UTC")).toLocalDate().minusMonths(1)
        val startDayOfMonthLeasing =
            dateLeasing.with(TemporalAdjusters.firstDayOfMonth()).atStartOfDay(ZoneId.of("UTC")).toInstant()
        val endDayOfMonthLeasing =
            dateLeasing.with(TemporalAdjusters.lastDayOfMonth()).atStartOfDay(ZoneId.of("UTC")).toInstant()
        val recordedBetweenExpressionLeasing = QueryCriteria.TimeCondition(
            QueryCriteria.TimeInstantType.RECORDED,
            ColumnPredicate.Between(startDayOfMonthLeasing, endDayOfMonthLeasing)
        )
        val timeCriteriaLeasing = QueryCriteria.VaultQueryCriteria(timeCondition = recordedBetweenExpressionLeasing)

        val leasingPayments = getPaymentsPaidAmount(
            manawanTokenId = manawanTokenId,
            type = PaymentStatus.LEASING_PAYMENT,
            timeCriteria = timeCriteriaLeasing
        )
        val couponPayments = getPaymentsPaidAmount(
            manawanTokenId = manawanTokenId,
            type = PaymentStatus.COUPON_PAYMENT,
            timeCriteria = timeCriteria
        )
        val amortisationPayments = getPaymentsPaidAmount(
            manawanTokenId = manawanTokenId,
            type = PaymentStatus.AMORTISATION_PAYMENT,
            timeCriteria = timeCriteria
        )
        val platformFees = getRunningFeeAmount(
            manawanTokenId = manawanTokenId,
            date = date
        )
        return previousValue + leasingPayments - couponPayments - amortisationPayments - platformFees
    }

    private fun getRunningFeeAmount(
        manawanTokenId: UUID,
        date: LocalDate
    ): BigDecimal {
        val criteria = builder {
            val tokenIdExpression = ManawanSchemaV1.PersistentPayment::tokenId.equal(manawanTokenId)
            val stateExpression = ManawanSchemaV1.PersistentPayment::state.equal(PaymentState.DIRECTLY_CONFIRMED)
            val typeExpression =
                ManawanSchemaV1.PersistentPayment::type.equal(PaymentStatus.PLATFORM_MONTHLY_RUNNING_FEE)
            val dateExpression = ManawanSchemaV1.PersistentPayment::scheduledDate.between(
                from = date.with(TemporalAdjusters.firstDayOfMonth()),
                to = date.with(TemporalAdjusters.lastDayOfMonth()).plusDays(1)
            )

            VaultCustomQueryCriteria(tokenIdExpression).and(VaultCustomQueryCriteria(stateExpression))
                .and(VaultCustomQueryCriteria(typeExpression)).and(VaultCustomQueryCriteria(dateExpression))
        }

        return serviceHub.vaultService.queryBy<Payment>(criteria).states.singleOrNull()?.state?.data?.paidAmount?.toBigDecimal()
            ?: BigDecimal.ZERO
    }

    private fun getPaymentsPaidAmount(
        manawanTokenId: UUID,
        type: PaymentStatus,
        state: PaymentState = PaymentState.CONFIRMED,
        date: LocalDate? = null,
        timeCriteria: QueryCriteria? = null
    ): BigDecimal {
        val criteria = builder {
            val tokenIdExpression = ManawanSchemaV1.PersistentPayment::tokenId.equal(manawanTokenId)
            val stateExpression = ManawanSchemaV1.PersistentPayment::state.equal(state)
            val typeExpression = ManawanSchemaV1.PersistentPayment::type.equal(type)
            val sum = ManawanSchemaV1.PersistentPayment::paidAmount.sum()
            val dateExpression = ManawanSchemaV1.PersistentPayment::paidDate.equal(date)

            VaultCustomQueryCriteria(tokenIdExpression).and(VaultCustomQueryCriteria(stateExpression))
                .and(VaultCustomQueryCriteria(typeExpression)).and(VaultCustomQueryCriteria(sum)).apply {
                    date?.let {
                        and(VaultCustomQueryCriteria(dateExpression))
                    }
                }
        }

        val result = serviceHub.vaultService.queryBy<Payment>(timeCriteria?.and(criteria) ?: criteria)
        if (result.otherResults == listOf(null))
            return BigDecimal.ZERO
        return if (result.otherResults.isEmpty()) BigDecimal.ZERO else (result.otherResults.first().toString()
            .toDouble().toBigDecimal().setScale(2, RoundingMode.HALF_UP))
    }
}
