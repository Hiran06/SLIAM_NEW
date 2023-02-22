package com.r3.manawan.cordapp.schema

import com.r3.manawan.cordapp.states.ApprovalStatus
import com.r3.manawan.cordapp.states.BasisTokenStatus
import com.r3.manawan.cordapp.states.BurnReasons
import com.r3.manawan.cordapp.states.Currencies
import com.r3.manawan.cordapp.states.PaymentState
import com.r3.manawan.cordapp.states.PaymentStateStatus
import com.r3.manawan.cordapp.states.PaymentStatus
import java.io.Serializable
import java.math.BigDecimal
import java.time.LocalDate
import java.util.Currency
import java.util.UUID
import java.util.stream.Collectors
import javax.persistence.AttributeConverter
import javax.persistence.Column
import javax.persistence.Convert
import javax.persistence.Converter
import javax.persistence.Entity
import javax.persistence.Table
import net.corda.core.contracts.Amount
import net.corda.core.schemas.MappedSchema
import net.corda.core.schemas.PersistentState

/**
 * The family of schemas for Manawan.
 */
object ManawanSchema

/**
 * A Manawan schema.
 */
object ManawanSchemaV1 : MappedSchema(
    schemaFamily = ManawanSchema.javaClass,
    version = 1,
    mappedTypes = listOf(
        PersistentManawanToken::class.java,
        PersistentBasisToken::class.java,
        PersistentPayment::class.java,
        PersistentBurnReason::class.java
    )
) {

    override val migrationResource: String?
        get() = "manawan.changelog-master";

    @Entity
    @Table(name = "manawan_TOKENS")
    class PersistentManawanToken(
        @Column(name = "ID")
        val uuid: UUID,

        @Column(name = "INVESTOR_NAME")
        val investorName: String,

        @Column(name = "START_DATE")
        val startDate: LocalDate,

        @Column(name = "CREFO_LOWER_BOUND")
        val crefoLowerBound: Int,

        @Column(name = "CREFO_UPPER_BOUND")
        val crefoUpperBound: Int,

        @Column(name = "COMPANY_MAX_CONC_PERC")
        val companyMaxConcentrationPercent: Int,

        @Column(name = "INDUSTRY_MAX_CONC_PERC")
        val industryMaxConcentrationPercent: Int,

        @Column(name = "PLANNED_NOMINAL")
        val plannedNominal: Int,

        @Column(name = "RAMP_UP_PERIOD")
        val rampUpPeriod: Int,

        @Column(name = "NOMINAL_COUPON_PERC")
        val nominalCouponPercent: Double,

        @Column(name = "COUPON_PAYMENT_FREQ")
        val couponPaymentFrequencyMonths: Int,

        @Column(name = "APPROVAL_STATUS")
        val approvalStatus: ApprovalStatus,

        @Column(name = "CREDIT_RATING")
        val creditRating: String,

        @Column(name = "ESG_RATING")
        val esgRating: String,

        @Column(name = "CREATED_BY")
        val createdBy: String,

        @Column(name = "APPROVED_BY")
        val approvedBy: String?,

        @Column(name = "CREATED_DATE")
        val createdDate: LocalDate,

        @Column(name = "APPROVED_DATE")
        val approvedDate: LocalDate?,

        @Column(name = "UPDATED_DATE")
        val updatedDate: LocalDate?,

        @Column(name = "WEIGHTED_CREFO_SCORE")
        val weightedCrefoScore: Double,

        @Column(name = "ASSET_TYPE")
        val assetType: String,

        @Column(name = "TOKEN_NAME")
        val tokenName: String,

        @Column(name = "ASSET_RESIDUAL_VALUE")
        val assetResidualPercent: Int,

        @Column(name = "ORIGINATOR_NAMES")
        @Convert(converter = OriginatorNamesConverter::class)
        val originatorNames: List<String>,

        @Column(name = "DISCOUNT")
        val discountPercent: Double,

        @Column(name = "MAX_LEASING_PERIOD")
        val maxLeasingPeriod: Int,

        @Column(name = "COUPON_PAYMENT_OFFSET")
        val couponPaymentOffset: Int,

        @Column(name = "TOKEN_MAX_LIFE")
        val tokenMaxLifeMonths: Int,

        @Column(name = "MATURITY_DATE")
        val maturityDate: LocalDate,

        @Column(name = "UPFRONT_FEE")
        val upfrontFeePercent: Double,

        @Column(name = "RUNNING_FEE")
        val runningFeePercent: Double,

        @Column(name = "CASH_PAYOUT")
        val cashPayoutPercent: Double,

        @Column(name = "MAX_AVG_CREFO_SCORE")
        val maxAverageCrefoScore: Int,

        @Column(name = "NOTIONAL_VALUE", nullable = true)
        val notionalValue: Double?,

        @Column(name = "CASH_VALUE", nullable = true)
        val cashValue: Double?,

        @Column(name = "RAMP_UP_END")
        val rampUpEnd: LocalDate? = startDate.plusMonths(rampUpPeriod.toLong())
    ) : PersistentState(), Serializable

    @Entity
    @Table(name = "BASIS_TOKENS")
    class PersistentBasisToken(
        @Column(name = "ID")
        val uuid: UUID,

        @Column(name = "ORIGINATOR_ID")
        val originatorId: UUID,

        @Column(name = "ORIGINATOR_NAME")
        val originatorName: String,

        @Column(name = "STATUS")
        val status: BasisTokenStatus,

        @Column(name = "manawan_TOKEN_ID")
        val manawanToken: UUID?,

        @Column(name = "BUSINESS_TYPE")
        val businessType: String,

        @Column(name = "COMPANY_NAME")
        val companyName: String,

        @Column(name = "CUSTOMER_ID")
        val customerId: String,

        @Column(name = "CUSTOMER_INDUSTRY_CODE")
        val customerIndustryCode: String,

        @Column(name = "CUSTOMER_CREFO_SCORE")
        val customerCrefoScore: Int,

        @Column(name = "ASSET_ID")
        val assetId: UUID,

        @Column(name = "ASSET_PURCHASE_PRICE")
        @Convert(converter = AmountConverter::class)
        val assetPurchasePrice: Amount<Currency>,

        @Column(name = "CONTRACT_START_DATE")
        val contractStartDate: LocalDate,

        @Column(name = "CONTRACT_TERM_MONTHS")
        val contractTermMonths: Int,

        @Column(name = "CONTRACT_TYPE")
        val contractType: String,

        @Column(name = "RESIDUAL_VALUE")
        @Convert(converter = AmountConverter::class)
        val residualValue: Amount<Currency>,

        @Column(name = "MONTHLY_RATE")
        @Convert(converter = AmountConverter::class)
        val monthlyRate: Amount<Currency>,

        @Column(name = "MONTHLY_INSURANCE_RATE")
        @Convert(converter = AmountConverter::class)
        val monthlyInsuranceRate: Amount<Currency>,

        @Column(name = "LEASING_FACTOR")
        val leasingFactor: BigDecimal,

        @Column(name = "TOTAL_PAYMENTS_MADE")
        @Convert(converter = AmountConverter::class)
        val totalPaymentsMade: Amount<Currency>,

        @Column(name = "CREATED_DATE")
        val createdDate: LocalDate,

        @Column(name = "UPDATED_DATE")
        val updatedDate: LocalDate,

        @Column(name = "APPROVED_DATE")
        val approvedDate: LocalDate?,

        @Column(name = "PAYMENT_STATE_STATUS")
        val paymentStateStatus: PaymentStateStatus,

        @Column(name = "PURCHASE_PRICE")
        val purchasePrice: BigDecimal = assetPurchasePrice.toDecimal(),

        // total claim = (leasing payments * term in months) + residual value
        // leasing payment = (token.monthlyRate + token.monthlyInsuranceRate).toDecimal().toDouble()
        @Column(name = "TOTAL_CLAIM")
        val totalClaim: BigDecimal =
            ((monthlyRate.toDecimal() + monthlyInsuranceRate.toDecimal()).toDouble() * contractTermMonths + residualValue.toDecimal()
                .toDouble()).toBigDecimal(),

        @Column(name = "EARLY_TERMINATION")
        val earlyTermination: Boolean? = false

    ) : PersistentState(), Serializable

    @Entity
    @Table(name = "PAYMENTS")
    class PersistentPayment(
        @Column(name = "ID")
        val uuid: UUID,

        @Column(name = "STATE")
        val state: PaymentState,

        @Column(name = "TYPE")
        val type: PaymentStatus,

        @Column(name = "TOKEN_ID")
        val tokenId: UUID,

        @Column(name = "FROM_ACCOUNT")
        val fromAccount: UUID,

        @Column(name = "TO_ACCOUNT")
        val toAccount: UUID,

        @Column(name = "SCHEDULED_DATE")
        val scheduledDate: LocalDate,

        @Column(name = "SCHEDULED_AMOUNT")
        val scheduledAmount: Double,

        @Column(name = "PAID_DATE")
        val paidDate: LocalDate?,

        @Column(name = "PAID_AMOUNT")
        val paidAmount: Double,

        @Column(name = "CONFIRMED_BY_USERNAME")
        val confirmedByUsername: String?,

        @Column(name = "CREATED_DATE")
        val createdDate: LocalDate,

        @Column(name = "UPDATED_DATE")
        val updatedDate: LocalDate,

        @Column(name = "LATE_DAYS")
        val paymentLateDays: Int = 0,

        @Column(name = "INVESTMENT_ID")
        val investmentId: UUID? = null
    ) : PersistentState(), Serializable

    @Entity
    @Table(name = "BURN_REASON")
    class PersistentBurnReason(
        @Column(name = "ID")
        val uuid: UUID,

        @Column(name = "REASON")
        val burnReason: BurnReasons,

        @Column(name = "TOKEN_ID")
        val basisTokenId: UUID,

        @Column(name = "manawan_TOKEN_ID", nullable = true)
        val linkedManawanTokenId: UUID?
    ) : PersistentState(), Serializable
}

@Converter
class AmountConverter : AttributeConverter<Amount<Currency>, String> {
    override fun convertToDatabaseColumn(attribute: Amount<Currency>?): String {
        return (attribute ?: Amount.zero(Currencies.EUR)).toString()
    }

    override fun convertToEntityAttribute(dbData: String?): Amount<Currency> {
        return Amount.parseCurrency(dbData ?: "0.00 EUR")
    }
}

@Converter
class OriginatorNamesConverter : AttributeConverter<List<String>, String> {
    override fun convertToDatabaseColumn(attribute: List<String>): String {
        return attribute.stream()
            .map(String::toString)
            .collect(Collectors.joining(","))
    }

    override fun convertToEntityAttribute(dbData: String): List<String> {
        return ArrayList(dbData.split(","))
    }
}